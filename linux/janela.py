"""Janela Linux. Medidas a 96 dpi, cores e estados definidos em src/Janela.cs e src/Controles.cs."""
import base64
import queue
import shutil
import subprocess
import threading
import tkinter as tk
from tkinter import font, messagebox, ttk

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


def configurar_seletores(app, s, familia, nome="Galaxico.TCombobox"):
    """Mesma paleta no campo, na seta e na lista nativa dos dois diálogos."""
    estilo = ttk.Style(app)
    estilo.theme_use("clam")
    fonte = (familia, -s(14))
    elemento = f"Galaxico{s(100)}.downarrow"   # uma seta por escala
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

    if elemento not in estilo.element_names():
        normal, aberta, inativa = setas = seta(VERDE, MENTA), seta(AMBAR, FUNDO, True), seta(RELEVO, INATIVO)
        app.setas = {**getattr(app, "setas", {}), elemento: setas}
        estilo.element_create(elemento, "image", normal, ("disabled", inativa),
                              ("pressed", aberta), sticky="")
    estilo.layout(nome, [("Entry.field", {"sticky": "nswe", "children": [
        (elemento, {"side": "right", "sticky": ""}),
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


class Clicavel(tk.Canvas):
    """Base dos botões desenhados: mouse, Tab, Espaço, Enter e foco visível, como em src/Controles.cs."""
    grupo = False

    def __init__(self, tela, s, largura, altura, texto, fonte, acao):
        self.s, self.w, self.h, self.d = s, largura, altura, s(4)
        super().__init__(tela, bg=FUNDO, bd=0, highlightthickness=0, width=largura, height=altura)
        self.texto, self.fonte, self.acao = texto, fonte, acao
        self.sobre = self.apertado = False
        self.bind("<Enter>", lambda e: self.mouse(True, False))
        self.bind("<Leave>", lambda e: self.mouse(False, False))
        self.bind("<ButtonPress-1>", self.apertar)
        self.bind("<ButtonRelease-1>", self.soltar)
        for tecla in ("<space>", "<Return>", "<KP_Enter>"):
            self.bind(tecla, self.tecla)
        self.bind("<FocusIn>", lambda e: self.desenhar())
        self.bind("<FocusOut>", lambda e: self.desenhar())
        for tecla, passo in (("<Left>", -1), ("<Up>", -1), ("<Right>", 1), ("<Down>", 1)):
            self.bind(tecla, lambda e, p=passo: self.andar(p))
        self.habilitar(True)

    def habilitar(self, ativo):
        self.ativo = ativo
        self.configure(takefocus=int(ativo), cursor="hand2" if ativo else "")
        self.mouse(self.sobre, False)

    def escrever(self, texto):
        self.texto = texto
        self.desenhar()

    def invocar(self):
        if self.ativo:
            self.acao()

    def tecla(self, evento):
        self.invocar()
        return "break"

    def andar(self, passo):
        if not self.grupo:
            return
        irmaos = [w for w in self.master.winfo_children() if type(w) is type(self) and w.ativo]
        if irmaos:
            irmaos[(irmaos.index(self) + passo) % len(irmaos) if self in irmaos else 0].focus_set()

    def mouse(self, sobre, apertado):
        self.sobre, self.apertado = sobre, apertado
        self.desenhar()

    def apertar(self, evento):
        if self.ativo:
            self.focus_set()
        self.mouse(True, self.ativo)

    def soltar(self, evento):
        clicar = self.apertado and 0 <= evento.x < self.w and 0 <= evento.y < self.h
        self.mouse(self.sobre, False)
        if clicar:
            self.invocar()

    def contorno(self, cor):
        if self.ativo and self.tk.call("focus") == str(self):
            b, u = self.d + self.s(1), max(1, self.s(2))
            self.create_rectangle(b, b, self.w-b-1, self.h-b-1, outline=cor, width=u)


class Botao(Clicavel):
    def __init__(self, tela, s, largura, altura, texto, fonte, acao, principal=False):
        self.principal = principal
        super().__init__(tela, s, largura, altura, texto, fonte, acao)

    def desenhar(self):
        self.delete("all")
        if not self.ativo:
            cores = PLACA, RELEVO, SOMBRA, SECUNDARIO
        elif self.principal:
            cores = "#ffcd7a" if self.sobre else AMBAR, MARFIM, COBRE, FUNDO
        else:
            cores = BORDA if self.sobre else VERDE, LUZ if self.sobre else BORDA, SOMBRA, MARFIM
        y = self.d // 2 if self.apertado else 0
        placa(self, 0, y, self.w-1, self.h-1-y, self.d, *cores[:3])
        self.create_text(self.w//2, (self.h+y)//2, text=self.texto, fill=cores[3], font=self.fonte)
        self.contorno(cores[3])


class Elo(Clicavel):
    """Ação secundária em texto, para não disputar atenção com o botão Jogar."""
    def __init__(self, tela, s, texto, fonte, acao):
        super().__init__(tela, s, fonte.measure(texto) + s(12), s(28), texto, fonte, acao)

    def desenhar(self):
        self.delete("all")
        cor = INATIVO if not self.ativo else MARFIM if self.sobre else MENTA
        self.create_text(self.w//2, self.h//2, text=self.texto, fill=cor, font=self.fonte)
        self.create_rectangle(self.s(6), self.h-self.s(5), self.w-self.s(6), self.h-self.s(5)+max(1, self.s(1)),
                              fill=cor if self.sobre else VERDE, outline="")
        if self.ativo and self.tk.call("focus") == str(self):
            self.create_rectangle(0, 0, self.w-1, self.h-1, outline=AMBAR, width=max(1, self.s(2)))


class Opcao(Clicavel):
    """Um nível de qualidade. A marca quadrada diz qual está ligado sem depender só da cor."""
    grupo = True

    def __init__(self, tela, s, largura, altura, nivel, fonte, acao, menor=None, selo=""):
        self.nivel, self.menor, self.selo, self.ligada = nivel, menor, selo, False
        super().__init__(tela, s, largura, altura, gx.NIVEIS.get(nivel, "Personalizada"), fonte, acao)

    def ligar(self, ligada):
        self.ligada = ligada
        self.desenhar()

    def desenhar(self):
        self.delete("all")
        s = self.s
        cor = VERDE if self.ligada else RELEVO if self.sobre and self.ativo else PLACA
        luz = MENTA if self.ligada else BORDA if self.sobre and self.ativo else RELEVO
        placa(self, 0, 0, self.w-1, self.h-1, self.d, cor, luz, SOMBRA)
        self.contorno(AMBAR)
        lado = s(12)
        x = s(16) if self.menor else (self.w - self.fonte.measure(self.texto) - lado - s(8)) // 2
        meio = s(22) if self.menor else self.h // 2
        y = meio - lado//2
        for n, tinta in ((0, AMBAR if self.ligada else SECUNDARIO), (1, cor), (2, AMBAR if self.ligada else cor)):
            b = n * s(2)
            self.create_rectangle(x+b, y+b, x+lado-b, y+lado-b, fill=tinta, outline="")
        x += lado + s(8)
        self.create_text(x, meio, anchor="w", text=self.texto, font=self.fonte,
                         fill=MARFIM if self.ativo or self.ligada else SECUNDARIO)
        if self.menor:
            self.create_text(self.w-s(16), meio, anchor="e", text=self.selo, font=self.menor, fill=AMBAR)
            self.create_text(x, s(46), anchor="w", text=gx.DESCRICAO[self.nivel], font=self.menor, fill=MARFIM)
            self.create_text(x, s(64), anchor="w", text=gx.REQUISITO[self.nivel], font=self.menor,
                             fill="#e1d6bf" if self.ligada else SECUNDARIO)


def animar():
    """Falso quando o ambiente gráfico pede menos animação."""
    if not shutil.which("gsettings"):
        return True
    try:
        return subprocess.check_output(["gsettings", "get", "org.gnome.desktop.interface", "enable-animations"],
                                       text=True, timeout=1, stderr=subprocess.DEVNULL).strip() != "false"
    except (OSError, subprocess.SubprocessError):
        return True


class Janela:
    LARGURA, ALTURA = 560, 500

    def __init__(self, app, config, alvos, escolha, manifesto):
        self.app, self.config, self.manifesto = app, config, manifesto
        self.alvos = list(alvos.values())
        self.inst = None
        self.ocupado = self.falhou = False
        self.fila = queue.Queue()
        self.animacao = None
        self.animar = animar()
        self.aviso = None
        self.linhas = []
        self.registro = None
        self.pergunta = None
        self.ram = gx.ram_do_pc()
        app.title("Galáxico")
        app.resizable(False, False)
        app.configure(bg=FUNDO)
        # Dimensões e fontes em pixels, com a mesma escala inclusive em HiDPI.
        limite = min(app.winfo_screenwidth()/self.LARGURA, (app.winfo_screenheight()-56)/self.ALTURA)
        k = min(max(1, round(app.winfo_fpixels("1i")/24)/4), max(1, int(4*limite)/4))
        self.montar(k, escolha, alvos)
        if gx.ler_preferencias().get("qualidadePerguntada"):
            self.iniciar()
        else:
            self.perguntar()

    def montar(self, k, escolha, alvos):
        app, self.k = self.app, k

        def s(n):
            return round(n*k)
        self.s = s
        w, h = s(self.LARGURA), s(self.ALTURA)
        app.geometry(f"{w}x{h}+{max(0, (app.winfo_screenwidth()-w)//2)}+{max(0, (app.winfo_screenheight()-h)//2)}")
        familias = set(font.families(app))
        self.sans = next((f for f in ("Bahnschrift", "Liberation Sans", "Arial", "Noto Sans") if f in familias), "Sans")
        self.mono = next((f for f in ("Consolas", "Liberation Mono") if f in familias), "Monospace")
        self.normal, self.titulo = self.fonte(10), self.fonte(12.5, True)
        self.icone = tk.PhotoImage(data=base64.b64encode(gx.recurso("icone.png")))
        app.iconphoto(True, self.icone)
        logo = tk.PhotoImage(data=base64.b64encode(gx.recurso("cabecalho.png")))
        from fractions import Fraction
        escala = Fraction(s(60), logo.height()).limit_denominator(24)
        self.logo = logo.zoom(escala.numerator).subsample(escala.denominator)
        topo = self.topo = tk.Canvas(app, bg=FUNDO, bd=0, highlightthickness=0)
        topo.place(x=0, y=0, width=w, height=s(112))
        topo.create_image(s(24), s(16), anchor="nw", image=self.logo)
        self.sub = topo.create_text(s(24), s(94), anchor="w", fill=SECUNDARIO, font=self.normal,
                                    text="Launcher " + self.config.get("versao", ""))
        for largura, cor in ((512, VERDE), (56, AMBAR)):
            topo.create_rectangle(s(24), s(108), s(24+largura), s(110), fill=cor, outline="")
        if not gx.SISTEMA and gx.PACOTE != gx.INSTALADO:
            self.instalador = Elo(topo, s, "Instalar no menu", self.normal, self.instalar)
            self.instalador.place(x=s(536)-self.instalador.w, y=s(78))
            app.bind("<Control-i>", lambda e: self.instalar())

        painel = self.principal = tk.Frame(app, bg=FUNDO)
        negrito = self.fonte(12, True)
        self.titulo_nivel = self.rotulo(painel, 24, 14, 340, "Qualidade gráfica", negrito)
        self.niveis = [Opcao(painel, s, s(164), s(44), n, negrito, lambda n=n: self.trocar_nivel(n)) for n in gx.NIVEIS]
        for i, opcao in enumerate(self.niveis):
            opcao.place(x=s(24+i*174), y=s(44))
        self.avancadas = Elo(painel, s, "Opções avançadas", self.normal, self.abrir_avancadas)
        self.avancadas.place(x=s(540)-self.avancadas.w, y=s(12))
        self.descricao = self.rotulo(painel, 24, 94, 512, "", self.normal, SECUNDARIO)
        self.jogar = Botao(painel, s, s(512), s(66), "JOGAR", self.fonte(17, True), self.jogar_ou_tentar, True)
        self.jogar.place(x=s(24), y=s(126))
        self.progresso = tk.Canvas(painel, bg=RELEVO, bd=0, highlightthickness=0)
        self.blocos = []
        for i in range(40):
            x = i*12.8
            self.blocos.append(tuple(self.progresso.create_rectangle(s(x), s(y), s(x+10.5), s(y2), outline="")
                                     for y, y2 in ((0, 5), (5, 8))))
        self.status = self.rotulo(painel, 24, 216, 512, "Abrindo…", self.titulo)
        self.detalhe = self.rotulo(painel, 24, 242, 512, "", self.normal, SECUNDARIO)
        self.rotulo(painel, 24, 299, 90, "Jogar com", self.normal)
        self.estilo_seletor = configurar_seletores(app, s, self.sans)
        self.seletor = ttk.Combobox(painel, values=[a.nome for a in self.alvos], **self.estilo_seletor)
        self.seletor.place(x=s(116), y=s(294), width=s(420), height=s(32))
        self.seletor.current(list(alvos).index(escolha))
        self.seletor.bind("<<ComboboxSelected>>", lambda e: self.trocar_launcher())
        self.verificar = Elo(painel, s, "Verificar arquivos", self.normal, lambda: self.iniciar(manual=True))
        self.pasta = Elo(painel, s, "Abrir pasta do jogo", self.normal, self.abrir_pasta)
        self.ver_registro = Elo(painel, s, "Ver registro", self.normal, self.abrir_registro)
        self.verificar.place(x=s(18), y=s(342))
        self.pasta.place(x=(w-self.pasta.w)//2, y=s(342))
        self.ver_registro.place(x=s(542)-self.ver_registro.w, y=s(342))
        painel.place(x=0, y=s(112), width=w, height=h-s(112))
        app.bind("<Return>", self.enter)
        app.bind("<KP_Enter>", self.enter)
        app.protocol("WM_DELETE_WINDOW", self.fechar)
        self.mostrar_nivel()

    def fonte(self, pt, forte=False, k=None):
        return font.Font(root=self.app, family=self.sans, size=-round(pt*4/3*(k or self.k)), weight="bold" if forte else "normal")

    def rotulo(self, pai, x, y, largura, texto, fonte, cor=MARFIM):
        s = self.s
        item = tk.Label(pai, text=texto, bg=FUNDO, fg=cor, font=fonte, anchor="nw", justify="left",
                        wraplength=s(largura), bd=0, padx=0, pady=0)
        item.place(x=s(x), y=s(y), width=s(largura))
        return item

    @property
    def alvo(self):
        return self.alvos[self.seletor.current()]

    def enter(self, evento):
        (self.continuar if self.pergunta else self.jogar).invocar()

    # Qualidade

    def perguntar(self):
        """A pergunta da primeira abertura vem antes da atualização, para baixar só o nível escolhido."""
        s = self.s
        jogo = gx.pasta_jogo(self.alvo)
        self.ja_jogava = bool(jogo or gx.ler_preferencias().get("alvo") or gx.arquivo_qualidade(gx.BASE).is_file())
        self.nivel_antigo = gx.nivel_atual(gx.ler_qualidade(jogo or gx.BASE)) if self.ja_jogava else None
        sugerido = gx.recomendar(self.ram, gx.video_mb())
        self.escolhido = self.nivel_antigo or sugerido
        self.principal.place_forget()
        painel = self.pergunta = tk.Frame(self.app, bg=FUNDO)
        self.rotulo(painel, 24, 8, 512, "Escolha a qualidade gráfica", self.fonte(15, True), MENTA)
        personalizada = self.nivel_antigo == "personalizada"
        if not personalizada:
            self.rotulo(painel, 24, 38, 512, "Você pode trocar quando quiser na tela do launcher.", self.normal, SECUNDARIO)
        self.cartoes = []
        for i, nivel in enumerate([*gx.NIVEIS, *(["personalizada"] if personalizada else [])]):
            selo = "Sua escolha atual" if nivel == self.nivel_antigo else ""
            if nivel == sugerido:
                selo = "Atual e recomendada para este PC" if selo else "Recomendada para este PC"
            cartao = Opcao(painel, s, s(512), s(58 if nivel == "personalizada" else 78), nivel, self.fonte(13, True),
                           lambda n=nivel: self.marcar(n), self.normal, selo)
            cartao.place(x=s(24), y=s(40+81*i if personalizada else 66+86*i))
            self.cartoes.append(cartao)
        self.continuar = Botao(painel, s, s(512), s(38 if personalizada else 48), "CONTINUAR", self.fonte(13, True),
                               self.responder, True)
        self.continuar.place(x=s(24), y=s(346 if personalizada else 330))
        painel.place(x=0, y=s(112), width=s(self.LARGURA), height=s(self.ALTURA)-s(112))
        self.marcar(self.escolhido)

    def marcar(self, nivel):
        self.escolhido = nivel
        for cartao in self.cartoes:
            cartao.ligar(cartao.nivel == nivel)

    def responder(self):
        # Manter a escolha atual não regrava nada.
        if self.escolhido != self.nivel_antigo and not self.gravar_nivel(self.escolhido):
            return
        gx.gravar_preferencia("qualidadePerguntada", "sim")
        self.pergunta.destroy()
        self.pergunta = None
        self.principal.place(x=0, y=self.s(112), width=self.s(self.LARGURA), height=self.s(self.ALTURA)-self.s(112))
        self.iniciar()

    def gravar_nivel(self, nivel):
        try:
            for pasta in reversed(gx.pastas_qualidade(self.alvo)):
                gx.aplicar_nivel(pasta, nivel, self.ram)
            return True
        except (OSError, ValueError) as erro:
            messagebox.showwarning("Não deu para salvar a qualidade", gx.explicar(erro), parent=self.app)
            return False

    def mostrar_nivel(self):
        raiz = gx.pasta_jogo(self.alvo) or gx.BASE
        try:
            atual, memoria = gx.nivel_atual(gx.ler_qualidade(raiz)), gx.ler_memoria(raiz) or gx.MEMORIA_PADRAO
        except (OSError, ValueError) as erro:
            self.log("ERRO: " + str(erro))
            return
        self.nivel = atual
        importar = self.alvo.importar
        for opcao in self.niveis:
            opcao.ligar(opcao.nivel == atual and not importar)
        self.titulo_nivel.configure(text="Qualidade gráfica" + (": personalizada" if atual == "personalizada" and not importar else ""))
        self.descricao.configure(text="Neste launcher o pacote é importado e começa na qualidade Alta." if importar
                                 else f"{gx.DESCRICAO[atual]} Memória: {texto_memoria(memoria)}.")

    def trocar_nivel(self, nivel):
        if self.ocupado or nivel == self.nivel:
            return
        if self.nivel == "personalizada" and not messagebox.askyesno(
                "Galáxico", f"Você ajustou partes nas opções avançadas. Usar a qualidade {gx.NIVEIS[nivel]} "
                "troca esses ajustes.\n\nTrocar?", parent=self.app):
            return
        if self.gravar_nivel(nivel):
            self.qualidade_mudou()

    def qualidade_mudou(self):
        self.mostrar_nivel()
        self.aviso = "Qualidade salva. Se o Minecraft estiver aberto, feche e abra de novo."
        self.iniciar()

    def trocar_launcher(self):
        self.mostrar_nivel()
        self.iniciar()

    # Andamento

    def dizer(self, titulo, texto="", cor=MARFIM):
        self.status.configure(text=titulo, fg=cor)
        self.detalhe.configure(text=texto)

    def log(self, linha):
        self.linhas.append(linha)
        if self.registro:
            self.registro.configure(state="normal")
            self.registro.insert("end", linha + "\n")
            self.registro.see("end")
            self.registro.configure(state="disabled")

    def barra(self, valor, fase=0):
        if self.animacao is not None:
            self.app.after_cancel(self.animacao)
            self.animacao = None
        inicio, fim = 0, round(40 * max(0, valor))
        if valor < 0 and self.animar:
            inicio, fim = fase-12, fase
            self.animacao = self.app.after(33, self.barra, valor, (fase+1) % 52)
        for i, (topo, pe) in enumerate(self.blocos):
            self.progresso.itemconfigure(topo, fill=MENTA if inicio <= i < fim else RELEVO)
            self.progresso.itemconfigure(pe, fill="#50a67b" if inicio <= i < fim else RELEVO)

    def instalar(self):
        try:
            mensagem = gx.instalar()
            self.instalador.place_forget()
            messagebox.showinfo("Galáxico", mensagem, parent=self.app)
        except Exception as erro:
            messagebox.showwarning("Não deu para instalar", gx.explicar(erro), parent=self.app)

    def fechar(self):
        if self.ocupado:
            self.detalhe.configure(text="Espere a atualização terminar para fechar.")
            return
        if self.pergunta and self.ja_jogava:
            # Quem já jogava vê a pergunta uma vez só. Fechar sem responder não muda nada.
            try:
                gx.gravar_preferencia("qualidadePerguntada", "sim")
            except OSError:
                pass
        self.app.destroy()

    def habilitar(self, livre):
        editavel = livre and not self.alvo.importar
        for item in (*self.niveis, self.avancadas):
            item.habilitar(editavel)
        self.avancadas.habilitar(editavel and self.inst is not None)
        self.verificar.habilitar(livre)
        self.jogar.habilitar(livre)
        self.seletor.configure(state="readonly" if livre else "disabled")

    def iniciar(self, manual=False):
        if self.ocupado:
            return
        self.ocupado, self.falhou, self.inst = True, False, None
        self.primeira_vez = gx.pasta_jogo(self.alvo) is None
        self.habilitar(False)
        self.jogar.escrever("PREPARANDO…")
        self.linhas.clear()
        if self.registro:
            self.registro.configure(state="normal")
            self.registro.delete("1.0", "end")
        self.dizer("Procurando atualizações…")
        self.progresso.place(x=self.s(24), y=self.s(202), width=self.s(512), height=self.s(8))
        self.barra(-1)
        threading.Thread(target=self.executar, args=(self.alvo, manual), daemon=True).start()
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
            log(f"ERRO: {type(erro).__name__}: {erro}")
            self.fila.put(("erro", gx.explicar(erro)))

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
            else:
                self.ocupado = False
                self.barra(0)
                self.progresso.place_forget()
                if tipo == "erro":
                    self.falhou = True
                    self.dizer("Não deu certo", dados, AMBAR)
                    self.jogar.escrever("TENTAR DE NOVO")
                else:
                    self.pronto(dados)
                self.aviso = None
                self.habilitar(True)
                self.jogar.focus_set()
                return
        if ultima:
            texto = "" if ultima[1] < 0 else f"{int(ultima[1]*100)}%. "
            self.dizer(ultima[0], texto + ("A primeira vez demora mais, porque baixa o jogo inteiro." if self.primeira_vez else ""))
            self.barra(ultima[1])
        self.app.after(35, self.consultar)

    def pronto(self, inst):
        self.inst = inst
        man = inst.manifesto
        versao = man["pacote"].split("+")[0]
        self.topo.itemconfigure(self.sub, text=f"Versão {versao} · Minecraft {man['minecraft']}")
        self.log(f"Fabric {man['fabricLoader']} · " + " · ".join(m["nome"] for m in man["mods"]))
        self.jogar.escrever("JOGAR")
        self.mostrar_nivel()
        if inst.alvo.importar:
            self.dizer("Pacote pronto para importar", inst.dica, MENTA)
        elif not inst.texturas_prontas:
            self.dizer("Dá para jogar, mas faltam texturas",
                       "Clique em Verificar arquivos para baixar o que falta. Se jogar agora, o servidor envia ao entrar.", AMBAR)
        elif inst.offline:
            self.dizer("Sem internet, mas dá para jogar", f"Versão {versao}, a última instalada.", AMBAR)
        else:
            self.dizer("Pronto para jogar", self.aviso or f"Versão {versao}, a mais nova.", MENTA)

    # Janelas de apoio

    def dialogo(self, titulo, largura, altura, pai=None):
        """Janela no tamanho da tela, com a própria escala. Devolve a janela e as funções de medida."""
        janela = tk.Toplevel(pai or self.app, bg=FUNDO)
        janela.title("Galáxico · " + titulo)
        janela.transient(pai or self.app)
        janela.resizable(False, False)
        k = min(self.k, (janela.winfo_screenheight()-80)/altura, (janela.winfo_screenwidth()-32)/largura)

        def s(n):
            return round(n*k)
        janela.geometry(f"{s(largura)}x{s(altura)}+{max(0, (janela.winfo_screenwidth()-s(largura))//2)}"
                        f"+{max(0, (janela.winfo_screenheight()-s(altura)-48)//2)}")

        def rotulo(texto, x, y, w, pt=10, forte=False, cor=MARFIM):
            item = tk.Label(janela, text=texto, bg=FUNDO, fg=cor, font=self.fonte(pt, forte, k), anchor="nw",
                            justify="left", wraplength=s(w), bd=0, padx=0, pady=0)
            item.place(x=s(x), y=s(y), width=s(w))
            return item

        def fechar(evento=None):
            janela.destroy()
            if pai:
                pai.grab_set()
                pai.focus_set()
        janela.protocol("WM_DELETE_WINDOW", fechar)
        janela.bind("<Escape>", fechar)
        return janela, s, k, rotulo, fechar

    def abrir_avancadas(self):
        inst = self.inst
        if self.ocupado or not inst or inst.alvo.importar:
            return
        try:
            atual = gx.ler_qualidade(inst.pasta)
            modo = gx.ler_renderizacao(inst.pasta)
            shader_atual = gx.ler_shader(inst.pasta) or "desligado"
            escolhida, marcada = gx.ler_memoria(inst.pasta), gx.memoria_marcada(inst.pasta)
        except (OSError, ValueError) as erro:
            self.dizer("Não deu para abrir as opções", gx.explicar(erro), AMBAR)
            return
        janela, s, k, rotulo, fechar = self.dialogo("Opções avançadas", 460, 756)
        janela.grab_set()
        rotulo("Aqui você ajusta cada parte. Na maioria dos casos, basta a qualidade geral da tela principal.", 24, 10, 412, cor=SECUNDARIO)
        estilo = configurar_seletores(self.app, s, self.sans, "Avancadas.TCombobox")
        campos, estimativas = {}, gx.estimativas_qualidade()

        def campo(nome, y, valores, recuo=False):
            rotulo(nome, 42 if recuo else 24, y+6, 146 if recuo else 164, 10.5)
            item = ttk.Combobox(janela, values=valores, **estilo)
            item.place(x=s(194), y=s(y), width=s(242), height=s(32))
            item.bind("<<ComboboxSelected>>", lambda e: aconselhar())
            return item

        def escolha(chave):
            item, niveis = campos[chave]
            return niveis[item.current()] or escolha("naves")

        def escolhas():
            return {chave: escolha(chave) for chave in gx.TEXTURAS}

        for titulo, y, chaves in (("Texturas", 52, ("texturas.itens", "texturas.hud", "texturas.armaduras",
                                                    "texturas.naves", "texturas.npcs", "texturas.mobs")),
                                  ("Formas 3D das naves", 290, tuple(gx.MODELOS))):
            rotulo(titulo, 24, y, 412, 13, True, MENTA)
            for i, chave in enumerate(chaves):
                herda = chave.startswith("naves.")
                nomes = {nivel: f"{nome} · {mib}" for (nivel, nome), mib in zip(gx.NIVEIS.items(), estimativas[chave])}
                if herda:
                    nomes = {"": "Igual às outras", **nomes}
                nome = "Todas as naves" if chave == "naves" else gx.FAMILIAS[chave]
                item = campo(nome, y+28+34*i, list(nomes.values()), herda)
                item.current(list(nomes).index(atual.get(chave, "" if herda else "alta")))
                campos[chave] = item, list(nomes)

        rotulo("Desempenho", 24, 426, 412, 13, True, MENTA)
        grafico = campo("Renderização", 454, ["Automática", "Compatível"])
        grafico.current(1 if modo == "compativel" else 0)
        rotulo("Use Compatível só se a tela ficar preta ou faltarem texturas.", 24, 490, 412, 9.5, cor=SECUNDARIO)
        ram = self.ram
        limite = gx.limite_memoria(ram) * 1024
        valor = escolhida or gx.MEMORIA_PADRAO
        tamanhos = [0, *sorted({*(g * 1024 for g in range(2, max(ram, 8) + 1)), valor})]

        def automatica():
            return gx.memoria_automatica(gx.necessidade(escolhas()), ram)
        memoria = campo("Memória do jogo", 512, ["Automática", *(
            texto_memoria(mb) + (" · alto para este PC" if limite and mb > limite else "") for mb in tamanhos[1:])])
        memoria.current(0 if marcada or not escolhida and valor == automatica() else tamanhos.index(valor))
        conselho = rotulo("", 24, 550, 412, 9.5)

        def aconselhar():
            ideal, mb = gx.necessidade(escolhas()), tamanhos[memoria.current()]
            auto = mb == 0
            mb = mb or automatica()
            demais, pouco = bool(not auto and limite and mb > limite), mb < ideal * 1024
            if demais:
                texto = "Este valor é alto para a RAM deste PC. O sistema pode ficar lento."
            elif pouco:
                texto = f"Estas texturas pedem {ideal} GB" + (", e este PC tem pouca RAM. Baixe a qualidade." if auto
                                                                  else ". Com menos, o jogo pode travar.")
            elif auto:
                texto = f"O launcher vai usar {texto_memoria(mb)} com estas opções."
            else:
                texto = "Este valor serve para estas opções."
            conselho.configure(text=texto, fg=AMBAR if demais or pouco else SECUNDARIO)
        aconselhar()
        shader = campo("Shaders", 594, list(gx.SHADERS.values()))
        shader.current(list(gx.SHADERS).index(shader_atual))
        rotulo("Complementary Unbound, de EminGT: luz, sombras e água. Pesa bastante na placa de vídeo.",
               24, 632, 412, 9.5, cor=SECUNDARIO)

        def salvar():
            opcoes = {k_: valores[c.current()] for k_, (c, valores) in campos.items()}
            mb = tamanhos[memoria.current()]
            try:
                for pasta in reversed(gx.pastas_qualidade(inst.alvo)):
                    gx.salvar_qualidade(pasta, opcoes, "compativel" if grafico.current() == 1 else "auto",
                                        mb or automatica(), automatica=not mb,
                                        shader=list(gx.SHADERS)[shader.current()])
            except (OSError, ValueError) as erro:
                conselho.configure(text=gx.explicar(erro), fg=AMBAR)
                return
            janela.destroy()
            self.qualidade_mudou()

        janela.impacto = Elo(janela, s, "Ver quanto cada opção ocupa", self.fonte(10, False, k),
                             lambda: self.mostrar_impacto(janela, escolha))
        janela.impacto.place(x=s(18), y=s(664))
        janela.cancelar = Botao(janela, s, s(142), s(42), "Cancelar", self.fonte(11, True, k), fechar)
        janela.cancelar.place(x=s(24), y=s(700))
        janela.salvar = Botao(janela, s, s(258), s(42), "Salvar", self.fonte(11, True, k), salvar, True)
        janela.salvar.place(x=s(178), y=s(700))
        janela.bind("<Return>", lambda e: janela.salvar.invocar())
        self.dialogo_aberto = janela

    def mostrar_impacto(self, pai, escolha):
        dados = gx.ler_impacto()
        janela, s, k, rotulo, fechar = self.dialogo("Quanto cada opção ocupa", 692, 620, pai)
        janela.grab_set()
        pai.impacto_aberto = janela
        numeros = str.maketrans(",.", ".,")
        colunas = (24, 160, 290, 420, 550, 668)
        pequena = self.fonte(9, False, k)

        def tabela(chave, titulo, descricao, y, passo):
            modelo = chave == "modelos"
            rotulo(titulo, 24, y, 640, 14, True, MENTA)
            rotulo(descricao, 24, y+28, 644, 9.5)
            linhas = [(None, ["Nave" if modelo else "Parte", *gx.NIVEIS.values(), "Redução" if modelo else "Diferença"])]
            for item in dados[chave]:
                niveis = item["niveis"]
                textos = [gx.formatar_mib(n["bytes"], int(modelo)) for n in niveis]
                if modelo:
                    textos = [f'{n["triangulos"]:,}'.translate(numeros) + " · " + t for n, t in zip(niveis, textos)]
                fim = (f'{1 - niveis[2]["triangulos"] / niveis[0]["triangulos"]:.0%}' if modelo
                       else gx.formatar_mib(niveis[0]["bytes"] - niveis[2]["bytes"]))
                linhas.append((list(gx.NIVEIS).index(escolha(item["id"])), [item["nome"], *textos, fim]))
            if not modelo:
                totais = [sum(grupo["niveis"][i]["bytes"] for grupo in dados[chave]) for i in range(3)]
                linhas.append((None, ["Total", *map(gx.formatar_mib, totais), gx.formatar_mib(totais[0]-totais[2])]))
            janela.tabelas[chave] = [textos for _, textos in linhas]
            for n, (ativo, textos) in enumerate(linhas):
                for col, texto in enumerate(textos):
                    destaque = ativo is not None and col == ativo+1
                    tk.Label(janela, text=texto, anchor="w", font=pequena, padx=s(5), bd=0,
                             bg=RELEVO if destaque or ativo is None else PLACA, fg=MENTA if destaque else MARFIM
                             ).place(x=s(colunas[col]), y=s(y+57+passo*n), width=s(colunas[col+1]-colunas[col]-2), height=s(passo-1))

        janela.tabelas = {}
        tabela("texturas", "Texturas", "Tamanho das imagens abertas, antes de o jogo juntar e compactar. Verde marca sua seleção.", 14, 25)
        tabela("modelos", "Formas 3D das naves", "Triângulos e tamanho dos arquivos, somando todas as versões de cada nave.", 286, 28)

        def referencia(campo):
            return "  /  ".join(f'{item["nivel"]} {gx.formatar_mib(item[campo])}' for item in dados["referencia"])
        rotulo("Medição do jogo aberto", 24, 443, 644, 14, True, MENTA)
        rotulo("Feita na versão 2.10.25, com todas as partes no mesmo nível. Serve só de referência.", 24, 470, 644, 9.5)
        rotulo("Pico de RAM  •  " + referencia("ram"), 24, 496, 644, 9.5)
        rotulo("Memória de vídeo, estimada  •  " + referencia("atlas"), 24, 517, 644, 9.5)
        janela.voltar = Botao(janela, s, s(154), s(42), "Voltar", self.fonte(11, True, k), fechar, True)
        janela.voltar.place(x=s(514), y=s(562))
        janela.bind("<Return>", fechar)

    def abrir_registro(self):
        if self.registro:
            self.registro.winfo_toplevel().lift()
            return
        janela, s, k, rotulo, fechar = self.dialogo("Registro", 640, 420)
        rotulo("O que o launcher fez. Se pedir ajuda no Discord, copie e cole este texto.", 20, 14, 600, cor=SECUNDARIO)
        self.registro = tk.Text(janela, bg=POCO, fg=MARFIM, font=(self.mono, -s(12)), wrap="word", bd=0,
                                highlightthickness=0, padx=s(10), pady=s(8))
        rolagem = tk.Scrollbar(janela, command=self.registro.yview, bd=0, highlightthickness=0)
        self.registro.configure(yscrollcommand=rolagem.set)
        self.registro.place(x=s(20), y=s(42), width=s(584), height=s(310))
        rolagem.place(x=s(604), y=s(42), width=s(16), height=s(310))
        self.registro.insert("end", "".join(linha + "\n" for linha in self.linhas))
        self.registro.configure(state="disabled")

        def copiar():
            # O caminho da pasta pessoal leva o nome do usuário.
            self.app.clipboard_clear()
            self.app.clipboard_append("\n".join(self.linhas).replace(str(gx.HOME), "~"))
            botao.escrever("Copiado")
        botao = Botao(janela, s, s(180), s(40), "Copiar texto", self.fonte(11, True, k), copiar, True)
        botao.place(x=s(20), y=s(366))
        fechar_ = Botao(janela, s, s(140), s(40), "Fechar", self.fonte(11, True, k), fechar)
        fechar_.place(x=s(480), y=s(366))
        self.registro.bind("<Destroy>", lambda e: setattr(self, "registro", None))
        botao.focus_set()

    # Ações

    def abrir_pasta(self):
        try:
            pasta = self.inst.pasta if self.inst else gx.BASE
            pasta.mkdir(parents=True, exist_ok=True)
            gx.abrir_pasta(pasta)
        except OSError as erro:
            self.log(f"ERRO: {erro}")
            self.dizer("Não deu para abrir a pasta", gx.explicar(erro), AMBAR)

    def jogar_ou_tentar(self):
        if self.falhou:
            self.iniciar(manual=True)
        else:
            self.abrir()

    def abrir(self):
        inst = self.inst
        if not inst or self.ocupado:
            return
        try:
            inst.abrir()
        except OSError as erro:
            self.log(f"ERRO: {erro}")
            self.dizer("Não deu para abrir o " + inst.alvo.nome, gx.explicar(erro), AMBAR)
            return
        dica = inst.dica
        if inst.comando:
            status = "Abrindo: " + inst.alvo.nome
        elif inst.alvo.importar:
            status = "Pacote pronto para importar"
        else:
            status = "Instalação pronta"
            dica = f"Abra o {inst.alvo.nome} manualmente. " + dica
        self.dizer(status, dica, MENTA)
        self.log(dica)
        if inst.comando and (inst.alvo.prism or inst.alvo.id.startswith("oficial")):
            self.habilitar(False)
            self.jogar.escrever("ABRINDO…")
            self.app.after(2500, self.app.destroy)


def texto_memoria(mb):
    return f"{mb / 1024:.1f}".replace(".0", "").replace(".", ",") + " GB"


def janela(tk, config, alvos, escolha, manifesto):
    app = tk.Tk()
    Janela(app, config, alvos, escolha, manifesto)
    app.mainloop()
