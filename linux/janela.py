"""Janela Linux. Medidas a 96 dpi, cores e estados definidos em src/Janela.cs."""
import base64
import queue
import threading
import tkinter as tk
from tkinter import font, ttk

import galaxico as gx

FUNDO, MARFIM, MENTA, AMBAR = "#071519", "#fff1d5", "#78f5b1", "#ffbe53"
VERDE, BORDA, LUZ, COBRE = "#0f5f53", "#2a9f7c", "#45cf98", "#cf7f2a"
PLACA, RELEVO, POCO, SOMBRA = "#0c2126", "#163a40", "#040e11", "#03090b"
SECUNDARIO, INATIVO = "#b5af9d", "#4f5d5c"


def placa(tela, x, y, largura, altura, d, cor, luz, sombra):
    u = max(1, d // 2)
    def camada(y1, y2, tinta):
        direita = x + largura
        tela.create_polygon(x+d, y1, direita-d, y1, direita-d, y1+d, direita, y1+d,
                            direita, y2-d, direita-d, y2-d, direita-d, y2, x+d, y2,
                            x+d, y2-d, x, y2-d, x, y1+d, x+d, y1+d, fill=tinta, outline="")
    camada(y, y+altura, sombra)
    camada(y, y+altura-u, luz)
    camada(y+u, y+altura-u, cor)


def configurar_seletores(app, s, familia):
    """Mesma paleta no campo, na seta e na lista nativa dos dois diálogos."""
    estilo = ttk.Style(app)
    estilo.theme_use("clam")
    fonte = (familia, -s(14))
    nome = "Galaxico.TCombobox"
    # A seta em degraus usa as mesmas medidas de Seletor.cs. O Tk mantém a lista e o teclado.
    def seta(fundo, cor, aberta=False):
        largura, altura, u = s(32), s(24), s(2)
        imagem = tk.PhotoImage(master=app, width=largura, height=altura)
        imagem.put(fundo, to=(0, 0, largura, altura))
        for i in range(3):
            w = (5 - 2*i) * u
            x = (largura - w) // 2
            y = (altura - 3*u) // 2 + (2-i if aberta else i) * u
            imagem.put(cor, to=(x, y, x+w, y+u))
        return imagem

    if "Galaxico.downarrow" not in estilo.element_names():
        app.setas = seta(VERDE, MENTA), seta(AMBAR, FUNDO, True), seta(RELEVO, INATIVO)
        normal, aberta, inativa = app.setas
        estilo.element_create("Galaxico.downarrow", "image", normal, ("disabled", inativa),
                              ("pressed", aberta), sticky="")
    estilo.layout(nome, [("Entry.field", {"sticky": "nswe", "children": [
        ("Galaxico.downarrow", {"side": "right", "sticky": ""}),
        ("Combobox.padding", {"sticky": "nswe", "children": [
            ("Combobox.textarea", {"sticky": "nswe"})]})]})])
    contorno = [("disabled", RELEVO), ("pressed", AMBAR), ("focus", AMBAR),
                ("active", MENTA), ("readonly", BORDA)]
    texto = [("disabled", SECUNDARIO), ("readonly", MARFIM)]
    estilo.configure(nome, padding=(s(10), s(4), s(6), s(4)),
                     bordercolor=BORDA, lightcolor=PLACA, darkcolor=PLACA,
                     fieldbackground=PLACA, foreground=MARFIM, background=VERDE)
    estilo.map(nome, bordercolor=contorno, foreground=texto, selectforeground=texto,
               selectbackground=[("readonly", PLACA)], fieldbackground=[("readonly", PLACA)],
               lightcolor=[("readonly", PLACA)], darkcolor=[("readonly", PLACA)])
    estilo.configure("ComboboxPopdownFrame", background=BORDA, bordercolor=BORDA,
                     lightcolor=BORDA, darkcolor=BORDA, relief="flat", borderwidth=s(1))
    for chave, valor in dict(background=PLACA, foreground=MARFIM, font=fonte,
                             selectBackground=VERDE, selectForeground=MENTA,
                             borderWidth=s(4), relief="flat", highlightThickness=0,
                             activeStyle="none").items():
        app.option_add("*TCombobox*Listbox." + chave, valor)
    return dict(style=nome, state="readonly", font=fonte, cursor="hand2", exportselection=False)


class Botao(tk.Canvas):
    def __init__(self, tela, s, x, largura, texto, fonte, acao, principal=False):
        self.w, self.h, self.d = s(largura), s(48), s(4)
        super().__init__(tela, bg=FUNDO, bd=0, highlightthickness=0)
        self.place(x=s(x), y=s(414), width=self.w, height=self.h)
        self.texto, self.fonte, self.acao = texto, fonte, acao
        self.principal = principal
        self.sobre = self.apertado = False
        self.bind("<Enter>", lambda e: self.mouse(True, False))
        self.bind("<Leave>", lambda e: self.mouse(False, False))
        self.bind("<ButtonPress-1>", lambda e: self.mouse(True, self.ativo))
        self.bind("<ButtonRelease-1>", self.soltar)
        self.bind("<space>", lambda e: self.invocar())
        self.bind("<FocusIn>", lambda e: self.desenhar())
        self.bind("<FocusOut>", lambda e: self.desenhar())
        self.habilitar(True)

    def habilitar(self, ativo):
        self.ativo = ativo
        self.configure(takefocus=int(ativo), cursor="hand2" if ativo else "")
        self.mouse(self.sobre, False)

    def invocar(self):
        if self.ativo:
            self.acao()

    def mouse(self, sobre, apertado):
        self.sobre, self.apertado = sobre, apertado
        self.desenhar()

    def soltar(self, evento):
        clicar = self.apertado and 0 <= evento.x < self.w and 0 <= evento.y < self.h
        self.mouse(self.sobre, False)
        if clicar:
            self.invocar()

    def desenhar(self):
        self.delete("all")
        if not self.ativo:
            cores = PLACA, RELEVO, SOMBRA, INATIVO
        elif self.principal:
            cores = "#ffcd7a" if self.sobre else AMBAR, MARFIM, COBRE, FUNDO
        else:
            cores = BORDA if self.sobre else VERDE, LUZ if self.sobre else BORDA, SOMBRA, MARFIM
        y = self.d // 2 if self.apertado else 0
        placa(self, 0, y, self.w-1, self.h-1-y, self.d, *cores[:3])
        self.create_text(self.w//2, (self.h+y)//2, text=self.texto, fill=cores[3], font=self.fonte)
        if self.ativo and self.tk.call("focus") == str(self):
            b = self.d+1
            self.create_rectangle(b, b, self.w-b, self.h-b, outline=cores[3], dash=(2, 2))


class Janela:
    def __init__(self, app, config, alvos, escolha, manifesto):
        self.app, self.config, self.manifesto = app, config, manifesto
        self.alvos = list(alvos.values())
        self.inst = None
        self.ocupado = False
        self.fila = queue.Queue()
        self.animacao = None
        app.title("Galáxico")
        app.resizable(False, False)
        app.configure(bg=FUNDO)
        # Dimensões e fontes em pixels, com a mesma escala inclusive em HiDPI.
        limite = min(app.winfo_screenwidth()/560, (app.winfo_screenheight()-56)/482)
        k = min(max(1, round(app.winfo_fpixels("1i")/24)/4), max(1, int(4*limite)/4))
        def s(n):
            return round(n*k)
        self.s = s
        w, h = s(560), s(482)
        app.geometry(f"{w}x{h}+{max(0, (app.winfo_screenwidth()-w)//2)}+{max(0, (app.winfo_screenheight()-h)//2)}")
        tela = self.tela = tk.Canvas(app, bg=FUNDO, bd=0, highlightthickness=0)
        tela.pack(fill="both", expand=True)
        familias = set(font.families(app))
        sans = next((f for f in ("Bahnschrift", "Liberation Sans", "Arial", "Noto Sans") if f in familias), "Sans")
        mono = next((f for f in ("Consolas", "Liberation Mono") if f in familias), "Monospace")
        self.normal = font.Font(family=sans, size=-s(13.33))
        self.titulo = font.Font(family=sans, size=-s(16.67), weight="bold")
        negrito = (sans, -s(14), "bold")
        self.icone = tk.PhotoImage(data=base64.b64encode(gx.recurso("icone.png")))
        app.iconphoto(True, self.icone)
        logo = tk.PhotoImage(data=base64.b64encode(gx.recurso("cabecalho.png")))
        from fractions import Fraction
        escala = Fraction(s(80), logo.height()).limit_denominator(24)
        self.logo = logo.zoom(escala.numerator).subsample(escala.denominator)
        cabecalho = tela.create_image(s(24), s(22), anchor="nw", image=self.logo)
        if not gx.SISTEMA and gx.PACOTE != gx.INSTALADO:
            self.menu = tk.Menu(app, tearoff=False)
            self.menu.add_command(label="Instalar no menu", accelerator="Ctrl+I", command=self.instalar)
            tela.tag_bind(cabecalho, "<Button-3>", lambda e: self.menu.tk_popup(e.x_root, e.y_root))
            app.bind("<Control-i>", lambda e: self.instalar())
        self.sub = tela.create_text(s(29), s(117), anchor="w", fill=SECUNDARIO, font=self.normal,
                                    text="Minecraft · Fabric · atualização automática")
        for largura, cor in ((512, VERDE), (56, AMBAR)):
            tela.create_rectangle(s(24), s(128), s(24+largura), s(130), fill=cor, outline="")
        placa(tela, s(24), s(140), s(512), s(80), s(4), PLACA, RELEVO, SOMBRA)
        placa(tela, s(24), s(232), s(512), s(120), s(4), POCO, SOMBRA, RELEVO)
        self.status = tela.create_text(s(44), s(161), anchor="w", fill=MARFIM, font=self.titulo, text="Abrindo…")
        self.detalhe = tela.create_text(s(43), s(201), anchor="w", fill=SECUNDARIO, font=self.normal)
        tela.create_rectangle(s(40), s(180), s(520), s(188), fill=SOMBRA, outline="")
        self.blocos = []
        for i in range(40):
            x = 40+i*12
            self.blocos.append(tuple(tela.create_rectangle(s(x), s(y), s(x+10), s(y2), outline="")
                                     for y, y2 in ((180, 186), (186, 188))))
        self.registro = tk.Text(tela, bg=POCO, fg=SECUNDARIO, font=(mono, -s(11.67)), wrap="word",
                                bd=0, highlightthickness=0, state="disabled", padx=0, pady=0, takefocus=0)
        rolagem = tk.Scrollbar(tela, command=self.registro.yview, bd=0, highlightthickness=0)
        self.registro.configure(yscrollcommand=rolagem.set)
        self.registro.place(x=s(41), y=s(242), width=s(470), height=s(100))
        rolagem.place(x=s(513), y=s(242), width=s(17), height=s(100))
        tela.create_text(s(28), s(381), anchor="w", text="Jogar com", font=negrito, fill=MARFIM)
        self.estilo_seletor = configurar_seletores(app, s, sans)
        self.seletor = ttk.Combobox(tela, values=[a.nome for a in self.alvos], **self.estilo_seletor)
        self.seletor.place(x=s(116), y=s(368), width=s(420), height=s(30))
        self.seletor.current(list(alvos).index(escolha))
        self.seletor.bind("<<ComboboxSelected>>", lambda e: self.iniciar())
        self.jogar = Botao(tela, s, 24, 166, "JOGAR", (sans, -s(18.67), "bold"), self.abrir, True)
        self.qualidade = Botao(tela, s, 200, 112, "Qualidade", negrito, self.escolher_qualidade)
        self.pasta = Botao(tela, s, 322, 106, "Abrir pasta", negrito, self.abrir_pasta)
        self.verificar = Botao(tela, s, 438, 98, "Verificar", negrito, lambda: self.iniciar(manual=True))
        app.bind("<Return>", lambda e: self.jogar.invocar())
        app.bind("<KP_Enter>", lambda e: self.jogar.invocar())
        app.protocol("WM_DELETE_WINDOW", self.fechar)
        self.iniciar()

    def escrever(self, item, texto, cor=MARFIM):
        fonte = self.titulo if item == self.status else self.normal
        largura = self.s(475)
        if fonte.measure(texto) > largura:
            a, b = 0, len(texto)
            while a+1 < b:
                meio = (a+b)//2
                if fonte.measure(texto[:meio] + "…") <= largura:
                    a = meio
                else:
                    b = meio
            texto = texto[:a] + "…"
        self.tela.itemconfigure(item, text=texto, fill=cor)

    def log(self, linha):
        self.registro.configure(state="normal")
        if self.registro.compare("end-1c", ">", "1.0"):
            self.registro.insert("end", "\n")
        self.registro.insert("end", linha)
        self.registro.see("end")
        self.registro.configure(state="disabled")

    def barra(self, valor, cor=MENTA, fase=0):
        if self.animacao is not None:
            self.app.after_cancel(self.animacao)
            self.animacao = None
        inicio, fim = 0, round(40 * valor)
        if valor < 0:
            inicio, fim = fase-12, fase
            self.animacao = self.app.after(33, self.barra, valor, cor, (fase+1) % 52)
        base = {MENTA: "#50a67b", AMBAR: "#a8823e", COBRE: "#895923"}[cor]
        for i, (topo, pe) in enumerate(self.blocos):
            self.tela.itemconfigure(topo, fill=cor if inicio <= i < fim else SOMBRA)
            self.tela.itemconfigure(pe, fill=base if inicio <= i < fim else SOMBRA)

    def instalar(self):
        try:
            self.log(gx.instalar())
        except Exception as erro:
            self.log(f"ERRO: {erro}")

    def fechar(self):
        if self.ocupado:
            self.escrever(self.detalhe, "Aguarde a conclusão da atualização.", SECUNDARIO)
        else:
            self.app.destroy()

    def iniciar(self, manual=False):
        if self.ocupado:
            return
        self.ocupado = True
        self.inst = None
        self.baixou = False
        self.seletor.configure(state="disabled")
        self.jogar.habilitar(False)
        self.verificar.habilitar(False)
        self.qualidade.habilitar(False)
        self.registro.configure(state="normal")
        self.registro.delete("1.0", "end")
        self.registro.configure(state="disabled")
        self.escrever(self.status, "Procurando atualizações…")
        self.escrever(self.detalhe, "")
        self.barra(-1)
        alvo = self.alvos[self.seletor.current()]
        threading.Thread(target=self.executar, args=(alvo, manual), daemon=True).start()
        self.app.after(35, self.consultar)

    def executar(self, alvo, manual):
        def log(s):
            self.fila.put(("log", s))
        def etapa(s, p):
            self.fila.put(("etapa", (s, p)))
        try:
            if not self.manifesto:
                gx.atualizar_launcher(self.config, log, manual=manual)
            resultado = gx.preparar(self.config, alvo, self.manifesto, log, etapa)
            self.fila.put(("fim", resultado))
        except Exception as erro:
            self.fila.put(("erro", str(erro)))

    def consultar(self):
        ultima = None
        while True:
            try:
                tipo, dados = self.fila.get_nowait()
            except queue.Empty:
                break
            if tipo == "log":
                self.log(dados)
            elif tipo == "etapa":
                ultima = dados
                self.baixou |= dados[0].startswith("Baixando ")
            else:
                self.ocupado = False
                self.seletor.configure(state="readonly")
                self.verificar.habilitar(True)
                if tipo == "erro":
                    self.escrever(self.status, "Não deu certo", AMBAR)
                    self.escrever(self.detalhe, dados, SECUNDARIO)
                    self.log("ERRO: " + dados)
                    self.barra(1, COBRE)
                else:
                    self.pronto(dados)
                return
        if ultima:
            self.escrever(self.status, ultima[0])
            self.barra(ultima[1])
        self.app.after(35, self.consultar)

    def pronto(self, inst):
        self.inst = inst
        man = inst.manifesto
        sub = f"Minecraft {man['minecraft']} · Fabric {man['fabricLoader']} · pacote {man['pacote']}"
        self.escrever(self.sub, sub, SECUNDARIO)
        estado = "Atualizado para " + man["pacote"] if self.baixou else "Tudo pronto"
        self.escrever(self.status, "Sem conexão · usando a versão instalada" if inst.offline else estado)
        resumo = " · ".join(m["nome"] for m in man["mods"]) if not inst.alvo.importar else inst.dica
        if not inst.texturas_prontas:
            if inst.alvo.importar:
                self.escrever(self.status, "Pacote pronto para importar")
            else:
                self.escrever(self.status, "Mods prontos · texturas pendentes", AMBAR)
                resumo = "Use Verificar para tentar de novo ou baixe as texturas ao entrar."
        self.escrever(self.detalhe, resumo, SECUNDARIO)
        self.barra(1, AMBAR if inst.offline or not inst.texturas_prontas else MENTA)
        self.jogar.habilitar(True)
        self.qualidade.habilitar(not inst.alvo.importar)

    def escolher_qualidade(self):
        inst = self.inst
        if not inst or inst.alvo.importar:
            return
        try:
            atual = gx.ler_qualidade(inst.pasta)
            modo = gx.ler_renderizacao(inst.pasta)
            escolhida = gx.ler_memoria(inst.pasta) or gx.MEMORIA_PADRAO
        except (OSError, ValueError) as erro:
            self.log(f"Erro ao ler as opções de qualidade — {erro}")
            return
        janela = tk.Toplevel(self.app, bg=FUNDO)
        janela.title("Galáxico · Qualidade")
        janela.transient(self.app)
        janela.resizable(False, False)
        janela.grab_set()
        margem = self.s(16)
        tk.Label(janela, text="Modelos de naves", bg=FUNDO, fg=MENTA,
                 font=("Sans", -self.s(18), "bold")).grid(row=0, columnspan=2, pady=margem)
        campos = {}
        estimativas = gx.estimativas_qualidade()
        for i, (chave, titulo) in enumerate(gx.FAMILIAS.items(), 1):
            if i == len(gx.MODELOS) + 1:
                tk.Label(janela, text="Texturas", bg=FUNDO, fg=MENTA,
                         font=("Sans", -self.s(18), "bold")).grid(row=i, columnspan=2, pady=margem)
            linha = i if chave in gx.MODELOS else i + 1
            tk.Label(janela, text=titulo, bg=FUNDO, fg=AMBAR if chave == "naves" else MARFIM,
                     font=self.estilo_seletor["font"]).grid(row=linha, column=0, sticky="w", padx=margem)
            nomes = {nivel: f"{rotulo} · {mib}" for (nivel, rotulo), mib in zip(gx.NIVEIS.items(), estimativas[chave])}
            herda = chave.startswith("naves.")
            if herda:
                nomes = {"": "Seguir Naves", **nomes}
            niveis = list(nomes)
            campo = ttk.Combobox(janela, values=list(nomes.values()), **self.estilo_seletor)
            campo.current(niveis.index(atual.get(chave, "" if herda else "alta")))
            campo.grid(row=linha, column=1, padx=margem, pady=self.s(6), sticky="ew")
            campos[chave] = campo, niveis
        tk.Label(janela, text="Renderização", bg=FUNDO, fg=MENTA).grid(row=len(gx.FAMILIAS)+2, column=0, sticky="w", padx=margem)
        grafico = ttk.Combobox(janela, values=["GPU automática", "Compatível"], **self.estilo_seletor)
        grafico.current(1 if modo == "compativel" else 0)
        grafico.grid(row=len(gx.FAMILIAS)+2, column=1, padx=margem, pady=6)
        tk.Label(janela, text="RAM do Java", bg=FUNDO, fg=MENTA).grid(row=len(gx.FAMILIAS)+3, column=0, sticky="w", padx=margem)
        ram = gx.ram_do_pc()
        tamanhos = sorted({*(g * 1024 for g in range(2, max(ram, 7) + 1)), escolhida})
        def rotulo_memoria(mb):
            nome = f"{mb // 1024} GB" if mb % 1024 == 0 else f"{mb} MB"
            if ram and mb > max(2, ram - 4) * 1024:
                return nome + " · alto para este PC"
            return nome + " · padrão" if mb == gx.MEMORIA_PADRAO else nome
        memoria = ttk.Combobox(janela, values=[rotulo_memoria(mb) for mb in tamanhos], **self.estilo_seletor)
        memoria.current(tamanhos.index(escolhida))
        memoria.grid(row=len(gx.FAMILIAS)+3, column=1, padx=margem, pady=6)
        aviso = tk.Label(janela, text="RAM por textura: Baixa {baixa} GB, Média {media} GB, Alta {alta} GB.\nAbra pelo botão Jogar.".format(**gx.MEMORIA_RECOMENDADA), bg=FUNDO,
                         fg=SECUNDARIO, wraplength=self.s(340))
        aviso.grid(row=len(gx.FAMILIAS)+4, column=0, padx=margem, pady=margem)
        def escolha(chave):
            campo, niveis = campos[chave]
            nivel = niveis[campo.current()]
            if chave.startswith("naves.") and not nivel:
                campo_geral, niveis_gerais = campos["naves"]
                return niveis_gerais[campo_geral.current()]
            return nivel

        ttk.Button(janela, text="Ver impacto", command=lambda: self.mostrar_impacto(janela, escolha)).grid(row=len(gx.FAMILIAS)+4, column=1, padx=margem, pady=margem)

        def salvar():
            opcoes = {k: valores[c.current()] for k, (c, valores) in campos.items()}
            modo_escolhido = "compativel" if grafico.current() == 1 else "auto"
            memoria_mb = tamanhos[memoria.current()]
            try:
                if inst.alvo.id in gx.VERSOES and inst.alvo.pasta != inst.pasta:
                    gx.salvar_qualidade(inst.alvo.pasta, opcoes, modo_escolhido, memoria_mb)
                gx.salvar_qualidade(inst.pasta, opcoes, modo_escolhido, memoria_mb)
            except (OSError, ValueError) as erro:
                aviso.configure(text=str(erro), fg=AMBAR)
                return
            janela.destroy()
            self.iniciar()

        ttk.Button(janela, text="Cancelar", command=janela.destroy).grid(row=len(gx.FAMILIAS)+5, column=0, pady=margem, padx=margem)
        ttk.Button(janela, text="Salvar", command=salvar).grid(row=len(gx.FAMILIAS)+5, column=1, pady=margem)
        janela.bind("<Escape>", lambda e: janela.destroy())

    def mostrar_impacto(self, pai, escolha):
        dados = gx.ler_impacto()
        janela = tk.Toplevel(pai, bg=FUNDO)
        janela.title("Galáxico · Impacto das opções")
        janela.transient(pai)
        janela.resizable(False, False)
        janela.grab_set()
        margem = self.s(14)
        numeros = str.maketrans(",.", ".,")

        def tabela(chave, titulo, descricao):
            modelo = chave == "modelos"
            quadro = tk.Frame(janela, bg=FUNDO)
            quadro.pack(fill="x", padx=margem, pady=(self.s(9), 0))
            tk.Label(quadro, text=titulo, bg=FUNDO, fg=MENTA,
                     font=("Sans", -self.s(17), "bold")).grid(row=0, columnspan=5, sticky="w")
            tk.Label(quadro, text=descricao, bg=FUNDO, fg=SECUNDARIO,
                     wraplength=self.s(625), justify="left").grid(row=1, columnspan=5, sticky="w", pady=(0, self.s(5)))

            def celula(texto, linha, col, destaque=False, cabecalho=False):
                larguras = (12, 16, 16, 16, 17)
                tk.Label(quadro, text=texto, width=larguras[col], anchor="w",
                         bg=RELEVO if destaque or cabecalho else PLACA,
                         fg=MENTA if destaque else MARFIM, padx=self.s(4), pady=self.s(3)
                         ).grid(row=linha, column=col, sticky="nsew", padx=1, pady=1)

            nomes = ["Nave" if modelo else "Categoria", *gx.NIVEIS.values(),
                     "Redução" if modelo else "Economia máx."]
            for col, nome in enumerate(nomes):
                celula(nome, 2, col, cabecalho=True)
            for num, item in enumerate(dados[chave], 3):
                selecionado = escolha(item["id"])
                niveis = item["niveis"]
                celula(item["nome"], num, 0)
                for col, (nivel, valores) in enumerate(zip(gx.NIVEIS, niveis), 1):
                    texto = gx.formatar_mib(valores["bytes"], int(modelo))
                    if modelo:
                        texto = f'{valores["triangulos"]:,}'.translate(numeros) + " · " + texto
                    celula(texto, num, col, destaque=nivel == selecionado)
                maximo = (f'{1 - niveis[2]["triangulos"] / niveis[0]["triangulos"]:.0%}' if modelo
                          else gx.formatar_mib(niveis[0]["bytes"] - niveis[2]["bytes"]))
                celula(maximo, num, 4)
            if not modelo:
                subtotais = [sum(grupo["niveis"][i]["bytes"] for grupo in dados[chave]) for i in range(3)]
                total = len(dados[chave]) + 3
                celula("Subtotal de pixels", total, 0, cabecalho=True)
                for col, subtotal in enumerate(subtotais, 1):
                    celula(gx.formatar_mib(subtotal), total, col, cabecalho=True)
                celula(gx.formatar_mib(subtotais[0] - subtotais[2]), total, 4, destaque=True)

        tabela("texturas", "Texturas configuráveis",
               "MiB de pixels RGBA8 antes da montagem dos atlas. Verde marca sua seleção.")
        tabela("modelos", "Modelos 3D das naves",
               "Triângulos e MiB dos arquivos das malhas de todas as variantes por família.")

        def referencia(campo):
            return "  /  ".join(f'{item["nivel"]} {gx.formatar_mib(item[campo])}' for item in dados["referencia"])

        tk.Label(janela, text="Memória medida no Minecraft", bg=FUNDO, fg=MENTA, anchor="w",
                 font=("Sans", -self.s(17), "bold")).pack(fill="x", padx=margem, pady=(self.s(10), 0))
        resumo = ("Referência anterior aos níveis de HUD.\n"
                  f"Pico de RAM do cliente  •  {referencia('ram')}\n"
                  f"VRAM est. dos atlas de itens e blocos  •  {referencia('atlas')}\n"
                  "Os atlas incluem outros recursos e espaço de montagem. A RAM inclui JVM, jogo e mods.")
        tk.Label(janela, text=resumo, bg=FUNDO, fg=MARFIM, justify="left", anchor="w",
                 wraplength=self.s(625)).pack(fill="x", padx=margem, pady=self.s(6))

        def fechar(evento=None):
            janela.destroy()
            pai.grab_set()
            pai.focus_set()

        janela.protocol("WM_DELETE_WINDOW", fechar)
        janela.bind("<Escape>", fechar)
        ttk.Button(janela, text="Voltar", command=fechar).pack(anchor="e", padx=margem, pady=(0, self.s(10)))

    def abrir_pasta(self):
        try:
            pasta = self.inst.pasta if self.inst else gx.BASE
            pasta.mkdir(parents=True, exist_ok=True)
            gx.abrir_pasta(pasta)
        except OSError as erro:
            self.log(f"ERRO: {erro}")

    def abrir(self):
        inst = self.inst
        if not inst or self.ocupado:
            return
        try:
            inst.abrir()
        except OSError as erro:
            self.escrever(self.status, "Não deu para abrir o " + inst.alvo.nome, AMBAR)
            self.escrever(self.detalhe, str(erro), SECUNDARIO)
            self.log(f"ERRO: {erro}")
            return
        dica = inst.dica
        if inst.comando:
            status = "Abrindo: " + inst.alvo.nome
        elif inst.alvo.importar:
            status = "Pacote pronto para importar"
        else:
            status = "Instalação pronta"
            dica = f"Abra o {inst.alvo.nome} manualmente. " + dica
        self.escrever(self.status, status)
        self.escrever(self.detalhe, dica, SECUNDARIO)
        self.log(dica)
        if inst.comando and (inst.alvo.prism or inst.alvo.id.startswith("oficial")):
            self.jogar.habilitar(False)
            self.verificar.habilitar(False)
            self.qualidade.habilitar(False)
            self.seletor.configure(state="disabled")
            self.app.after(2500, self.app.destroy)


def janela(tk, config, alvos, escolha, manifesto):
    app = tk.Tk()
    Janela(app, config, alvos, escolha, manifesto)
    app.mainloop()
