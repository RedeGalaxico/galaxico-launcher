"""Interface Linux com os recursos visuais do launcher para Windows."""
import base64
import queue
import threading

import galaxico as gx


def janela(tk, config, alvos, escolha, manifesto):
    from tkinter import ttk

    fundo, placa, texto, menta, ambar = "#071519", "#0c2126", "#fff1d5", "#78f5b1", "#ffbe53"
    app = tk.Tk()
    app.title("Galáxico Launcher")
    app.configure(bg=fundo, padx=30, pady=24)
    app.columnconfigure(0, weight=1)
    app.minsize(560, 400)
    logo = tk.PhotoImage(data=base64.b64encode(gx.recurso("cabecalho.png"))).subsample(3)
    icone = tk.PhotoImage(data=base64.b64encode(gx.recurso("icone.png")))
    app.iconphoto(True, icone)
    tk.Label(app, image=logo, bg=fundo).grid(row=0, column=0, sticky="w")
    tk.Label(app, text="LINUX   " + config["versao"], bg=fundo, fg=menta,
             font=("Monospace", 10)).grid(row=0, column=1, sticky="e")
    painel = tk.Frame(app, bg=placa, padx=20, pady=18)
    painel.grid(row=1, column=0, columnspan=2, sticky="nsew", pady=(24, 18))
    painel.columnconfigure(0, weight=1)
    app.rowconfigure(1, weight=1)
    tk.Label(painel, text="Jogar com", bg=placa, fg=texto, font=("Sans", 12, "bold")).grid(
        row=0, column=0, sticky="w")
    estilo = ttk.Style()
    estilo.theme_use("clam")
    estilo.configure("TCombobox", padding=9, arrowsize=15)
    estilo.map("TCombobox", fieldbackground=[("readonly", fundo)], foreground=[("readonly", texto)],
               background=[("readonly", menta)])
    estilo.configure("TProgressbar", background=menta, troughcolor=fundo, borderwidth=0)
    ids = list(alvos)
    seletor = ttk.Combobox(painel, values=[a.nome for a in alvos.values()], state="readonly", font=("Sans", 11))
    seletor.current(ids.index(escolha))
    seletor.grid(row=1, column=0, sticky="ew", pady=(8, 12))
    mensagem = tk.StringVar()
    tk.Label(painel, textvariable=mensagem, wraplength=455, justify="left", anchor="w",
             font=("Sans", 10), bg=placa, fg=texto).grid(row=2, column=0, sticky="ew", pady=(0, 15))
    progresso = ttk.Progressbar(painel, mode="indeterminate")
    progresso.grid(row=3, column=0, sticky="ew")
    fila = queue.Queue()

    def alvo():
        return alvos[ids[seletor.current()]]

    def selecionar(evento=None):
        if alvo().id == "tlauncher":
            mensagem.set(f"Feche o TLauncher antes de sincronizar. Pasta do jogo: {alvo().pasta}")
            jogar.config(text="Jogar" if alvo().comando else "Sincronizar")
        elif alvo().importar:
            mensagem.set("Baixe o pacote e importe o .mrpack a cada atualização.")
            jogar.config(text="Baixar pacote")
        else:
            mensagem.set("Feche o jogo antes de atualizar. A conta continua no seu launcher.")
            jogar.config(text="Jogar" if alvo().comando else "Sincronizar")

    def iniciar():
        destino = alvo()
        for controle in (seletor, jogar, menu):
            controle.configure(state="disabled")
        progresso.start()
        app.protocol("WM_DELETE_WINDOW", lambda: mensagem.set("Aguarde a conclusão da atualização."))

        def executar():
            def log(s):
                fila.put((False, s))
            try:
                if not manifesto:
                    gx.atualizar_launcher(config, log)
                resultado = gx.sincronizar(config, destino, manifesto, True, log)
            except Exception as erro:
                resultado = f"Falha ao atualizar. {erro}"
            fila.put((True, resultado))

        threading.Thread(target=executar).start()
        app.after(80, consultar)

    def consultar():
        while not fila.empty():
            final, s = fila.get()
            mensagem.set(s)
            if final:
                progresso.stop()
                jogar.configure(state="normal")
                menu.configure(state="normal")
                seletor.configure(state="readonly")
                app.protocol("WM_DELETE_WINDOW", app.destroy)
                return
        app.after(80, consultar)

    def instalar():
        try:
            mensagem.set(gx.instalar())
            menu.grid_remove()
        except Exception as erro:
            mensagem.set(str(erro))

    opcoes = dict(relief="flat", cursor="hand2", padx=20, pady=10, font=("Sans", 11, "bold"),
                  activebackground=menta, activeforeground=fundo)
    menu = tk.Button(app, text="Instalar no menu", command=instalar, bg=placa, fg=menta, **opcoes)
    if not gx.SISTEMA and gx.PACOTE != gx.INSTALADO:
        menu.grid(row=2, column=0, sticky="w")
    jogar = tk.Button(app, command=iniciar, bg=ambar, fg=fundo, **opcoes)
    jogar.grid(row=2, column=1, sticky="e")
    seletor.bind("<<ComboboxSelected>>", selecionar)
    selecionar()
    app.mainloop()
