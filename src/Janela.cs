using System;
using System.Diagnostics;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.IO;
using System.Text;
using System.Threading;
using System.Windows.Forms;

namespace Galaxico.Launcher
{
    /// <summary>
    /// Tela principal: qualidade geral, Jogar e o andamento. Na primeira vez, a pergunta da qualidade vem antes de tudo,
    /// para baixar só as texturas do nível escolhido.
    /// </summary>
    class Janela : Form
    {
        const int Largura = 560, Altura = 500;
        readonly Opcoes op;
        readonly float k;
        Instalador inst;
        bool ocupado, falhou, primeiraVez;
        internal bool Livre { get { return !ocupado; } }
        string avisoQualidade;

        readonly Image logo;
        readonly Panel principal;
        internal EscolhaInicial Pergunta;
        readonly StringBuilder textoRegistro = new StringBuilder();
        Registro registro;

        readonly Label versao, status, detalhe, titulo, descricao;
        readonly Barra barra;
        readonly Opcao[] niveis;
        readonly Botao jogar;
        readonly Elo avancadas, pasta, verificar, verRegistro;
        readonly Seletor abrirCom;

        int S(int v) { return (int)Math.Round(v * k); }

        public Janela(Opcoes op)
        {
            this.op = op;
            AutoScaleMode = AutoScaleMode.None;
            var area = Screen.PrimaryScreen.WorkingArea;
            using (var g = CreateGraphics()) k = op.Escala > 0 ? op.Escala : g.DpiX / 96f;
            k = Math.Min(k, Math.Min((area.Height - 44f) / Altura, (area.Width - 16f) / Largura));

            SuspendLayout();
            Text = "Galáxico";
            ClientSize = new Size(S(Largura), S(Altura));
            FormBorderStyle = FormBorderStyle.FixedSingle;
            MaximizeBox = false;
            StartPosition = FormStartPosition.CenterScreen;
            BackColor = Cores.Petroleo;
            ForeColor = Cores.Marfim;
            Font = Fontes.Texto(10F, false, k);
            DoubleBuffered = true;
            try { Icon = Icon.ExtractAssociatedIcon(Application.ExecutablePath); } catch { }
            logo = Recurso.Imagem("Galaxico.cabecalho.png");

            // Os y abaixo contam a partir do topo do painel, que começa em 112.
            principal = new Panel { Location = new Point(0, S(112)), Size = new Size(S(Largura), S(Altura - 112)), BackColor = Cores.Petroleo };
            titulo = Rotulo("Qualidade gráfica", 24, 14, 340, 24, 12, true, Cores.Marfim);
            avancadas = new Elo("Opções avançadas", k);
            avancadas.Location = new Point(S(536) - avancadas.Width, S(12));
            niveis = new Opcao[Niveis.Ids.Length];
            for (int i = 0; i < niveis.Length; i++)
            {
                niveis[i] = new Opcao(Niveis.Ids[i], false, k) { Location = new Point(S(24 + i * 174), S(44)), Size = new Size(S(164), S(44)) };
                niveis[i].Click += (s, e) => TrocarNivel(((Opcao)s).Nivel);
            }
            descricao = Rotulo("", 24, 94, 512, 20, 10, false, Cores.Secundario);
            jogar = new Botao("JOGAR", true, k, 17) { Location = new Point(S(24), S(126)), Size = new Size(S(512), S(66)), Enabled = false };
            barra = new Barra { Location = new Point(S(24), S(202)), Size = new Size(S(512), S(8)) };
            status = Rotulo("Abrindo…", 24, 216, 512, 24, 12.5F, true, Cores.Marfim);
            detalhe = Rotulo("", 24, 242, 512, 38, 10, false, Cores.Secundario);
            Rotulo("Jogar com", 24, 299, 90, 24, 10.5F, false, Cores.Marfim);
            abrirCom = new Seletor("Jogar com", k) { Location = new Point(S(116), S(294)), Width = S(420), Enabled = false };
            verificar = new Elo("Verificar arquivos", k);
            pasta = new Elo("Abrir pasta do jogo", k);
            verRegistro = new Elo("Ver registro", k);
            verificar.Location = new Point(S(20), S(342));
            pasta.Location = new Point((S(Largura) - pasta.Width) / 2, S(342));
            verRegistro.Location = new Point(S(540) - verRegistro.Width, S(342));

            jogar.Click += delegate { if (falhou) Iniciar(true); else Jogar(); };
            avancadas.Click += delegate { AbrirAvancadas(); };
            pasta.Click += delegate { AbrirPasta(); };
            verificar.Click += delegate { Iniciar(true); };
            verRegistro.Click += delegate { AbrirRegistro(); };
            abrirCom.SelectionChangeCommitted += delegate { SalvarPreferencia(); };

            principal.Controls.AddRange(niveis);
            principal.Controls.AddRange(new Control[] { avancadas, jogar, barra, abrirCom, verificar, pasta, verRegistro });
            versao = new Label { Text = "Launcher " + Config.Versao, Location = new Point(S(24), S(84)), Size = new Size(S(512), S(20)), ForeColor = Cores.Secundario };
            Controls.AddRange(new Control[] { principal, versao });
            AcceptButton = jogar;
            ResumeLayout(false);
            MostrarNivel();

            if (Preferencias.Ler(op.Jogo, "qualidadePerguntada") == null) MostrarPergunta();
            Shown += delegate { if (Pergunta == null) Iniciar(); };
            FormClosing += delegate
            {
                // Quem já jogava vê a pergunta uma vez só. Fechar sem responder não muda nada.
                if (Pergunta != null && Pergunta.JaJogava) Preferencias.Gravar(op.Jogo, "qualidadePerguntada", "sim");
            };
        }

        Label Rotulo(string texto, int x, int y, int w, int h, float pt, bool forte, Color cor)
        {
            var l = new Label
            {
                Text = texto, UseMnemonic = false, Location = new Point(S(x), S(y)), Size = new Size(S(w), S(h)),
                Font = Fontes.Texto(pt, forte, k), ForeColor = cor, BackColor = Cores.Petroleo
            };
            principal.Controls.Add(l);
            return l;
        }

        protected override void OnHandleCreated(EventArgs e)
        {
            base.OnHandleCreated(e);
            Nativo.TituloEscuro(Handle);
        }

        protected override void OnPaint(PaintEventArgs e)
        {
            base.OnPaint(e);
            var g = e.Graphics;
            if (logo != null)
            {
                g.InterpolationMode = InterpolationMode.HighQualityBicubic;
                g.PixelOffsetMode = PixelOffsetMode.HighQuality;
                int h = S(60);
                g.DrawImage(logo, new Rectangle(S(24), S(16), (int)Math.Round(logo.Width * h / (double)logo.Height), h));
            }
            // Régua sob o cabeçalho: espessura verde com o acento âmbar do anel.
            g.SmoothingMode = SmoothingMode.None;
            using (var b = new SolidBrush(Cores.VerdeFundo)) g.FillRectangle(b, S(24), S(108), S(512), Math.Max(1, S(2)));
            using (var b = new SolidBrush(Cores.Ambar)) g.FillRectangle(b, S(24), S(108), S(56), Math.Max(1, S(2)));
        }

        // ---------- Qualidade ----------

        void MostrarPergunta()
        {
            bool antigo = Preferencias.JogadorAntigo(op.Jogo);
            string atual = antigo ? Niveis.Atual(ArquivoQualidade.Ler(op.Jogo)) : null;
            Pergunta = new EscolhaInicial(atual, Memoria.RamDoPc(), Computador.VideoMb(), k)
            {
                Location = principal.Location, Size = principal.Size
            };
            Pergunta.Continuar.Click += delegate
            {
                try
                {
                    // Manter a escolha atual não regrava nada.
                    if (Pergunta.Escolhido != atual) Niveis.Aplicar(op.Jogo, Pergunta.Escolhido, Memoria.RamDoPc());
                }
                catch (Exception erro)
                {
                    MessageBox.Show(this, Erros.Explicar(erro), "Não deu para salvar a qualidade", MessageBoxButtons.OK, MessageBoxIcon.Warning);
                    return;
                }
                Preferencias.Gravar(op.Jogo, "qualidadePerguntada", "sim");
                var painel = Pergunta;
                Pergunta = null;
                principal.Visible = true;
                Controls.Remove(painel);
                AcceptButton = jogar;
                MostrarNivel();
                Iniciar();
                BeginInvoke((Action)painel.Dispose);
            };
            principal.Visible = false;
            Controls.Add(Pergunta);
            AcceptButton = Pergunta.Continuar;
        }

        void MostrarNivel()
        {
            var dados = ArquivoQualidade.Ler(op.Jogo);
            string atual = Niveis.Atual(dados);
            foreach (var n in niveis) n.Ligada = n.Nivel == atual;
            titulo.Text = "Qualidade gráfica" + (atual == Niveis.Personalizada ? ": personalizada" : "");
            int mb = Memoria.Escolha(dados);
            descricao.Text = Niveis.Descricao(atual) + " Memória: " + Memoria.Texto(mb == 0 ? Memoria.PadraoMb : mb) + ".";
        }

        void TrocarNivel(string nivel)
        {
            string atual = Niveis.Atual(ArquivoQualidade.Ler(op.Jogo));
            if (ocupado || nivel == atual) return;
            if (atual == Niveis.Personalizada && MessageBox.Show(this,
                    "Você ajustou partes nas opções avançadas. Usar a qualidade " + Niveis.Nome(nivel) + " troca esses ajustes.\n\nTrocar?",
                    "Galáxico", MessageBoxButtons.YesNo, MessageBoxIcon.Question) != DialogResult.Yes) return;
            try { Niveis.Aplicar(op.Jogo, nivel, Memoria.RamDoPc()); }
            catch (Exception erro) { Falhar("Não deu para salvar a qualidade", Erros.Explicar(erro), erro); return; }
            QualidadeMudou();
        }

        void QualidadeMudou()
        {
            MostrarNivel();
            avisoQualidade = "Qualidade salva. Se o Minecraft estiver aberto, feche e abra de novo.";
            Iniciar();
        }

        void AbrirAvancadas()
        {
            if (ocupado) return;
            try
            {
                using (var janela = new Qualidade(op.Jogo, k))
                    if (janela.ShowDialog(this) == DialogResult.OK) QualidadeMudou();
            }
            catch (Exception erro) { Falhar("Não deu para abrir as opções", Erros.Explicar(erro), erro); }
        }

        // ---------- Atualização ----------

        void Ui(Action a)
        {
            if (IsDisposed || !IsHandleCreated) return;
            try { BeginInvoke(a); } catch (InvalidOperationException) { }
        }

        void AdicionarLog(string s)
        {
            textoRegistro.Append(s).Append(Environment.NewLine);
            if (registro != null) registro.Adicionar(s);
        }

        void Habilitar(bool livre)
        {
            foreach (var n in niveis) n.Enabled = livre;
            verificar.Enabled = avancadas.Enabled = livre;
            abrirCom.Enabled = livre && abrirCom.Items.Count > 0;
            jogar.Enabled = livre;
        }

        void Iniciar(bool manual = false)
        {
            if (ocupado) return;
            ocupado = true;
            falhou = false;
            primeiraVez = !File.Exists(Path.Combine(op.Jogo, "launcher", "estado.json"));
            Habilitar(false);
            jogar.Text = "PREPARANDO…";
            status.Text = "Procurando atualizações…";
            status.ForeColor = Cores.Marfim;
            detalhe.Text = "";
            barra.Visible = true;
            barra.Valor = -1;
            textoRegistro.Length = 0;
            if (registro != null) registro.Limpar();

            inst = new Instalador(op, manual);
            inst.AoLog += s => Ui(() => AdicionarLog(s));
            inst.AoEtapa += (s, p) => Ui(() => Andar(s, p));
            var t = new Thread(() =>
            {
                Resultado r = inst.Sincronizar();
                Ui(() => Terminou(r));
            });
            t.IsBackground = true;
            t.Start();
        }

        void Andar(string etapa, double p)
        {
            status.Text = etapa;
            barra.Valor = p;
            detalhe.Text = (p < 0 ? "" : (int)(p * 100) + "%. ") +
                (primeiraVez ? "A primeira vez demora mais, porque baixa o jogo inteiro." : "");
        }

        void Falhar(string titulo, string texto, Exception tecnico)
        {
            status.Text = titulo;
            status.ForeColor = Cores.Ambar;
            detalhe.Text = texto;
            if (tecnico != null) AdicionarLog("ERRO: " + tecnico);
        }

        void Terminou(Resultado r)
        {
            if (r == Resultado.Reiniciar) { Close(); return; }
            ocupado = false;
            falhou = r == Resultado.Falha;
            if (falhou)
            {
                Falhar("Não deu certo", inst.Erro ?? "Abra o registro para ver o que aconteceu.", null);
                jogar.Text = "TENTAR DE NOVO";
            }
            else
            {
                if (inst.Subtitulo != null) versao.Text = inst.Subtitulo;
                bool faltam = !inst.TexturasProntas;
                status.Text = faltam ? "Dá para jogar, mas faltam texturas" : r == Resultado.Offline ? "Sem internet, mas dá para jogar" : "Pronto para jogar";
                status.ForeColor = faltam || r == Resultado.Offline ? Cores.Ambar : Cores.Menta;
                detalhe.Text = faltam ? "Clique em Verificar arquivos para baixar o que falta. Se jogar agora, o servidor envia ao entrar."
                    : avisoQualidade ?? inst.Resumo ?? "";
                jogar.Text = "JOGAR";
                PreencherLaunchers();
            }
            barra.Visible = false;
            avisoQualidade = null;
            Habilitar(true);
            jogar.Select();
        }

        void PreencherLaunchers()
        {
            string escolhido = Preferencias.Ler(op.Jogo, "abrirCom") ?? "oficial";
            abrirCom.Items.Clear();
            foreach (var a in inst.Alvos)
                if (a.Presente()) abrirCom.Items.Add(a);
            abrirCom.SelectedIndex = 0;
            for (int i = 0; i < abrirCom.Items.Count; i++)
                if (((Alvo)abrirCom.Items[i]).Id == escolhido) abrirCom.SelectedIndex = i;
        }

        void SalvarPreferencia()
        {
            var a = abrirCom.SelectedItem as Alvo;
            if (a != null) Preferencias.Gravar(op.Jogo, "abrirCom", a.Id);
        }

        // ---------- Ações ----------

        void Jogar()
        {
            if (ocupado || inst == null || inst.Ctx == null) return;
            var alvo = abrirCom.SelectedItem as Alvo ?? new AlvoOficial(op);
            SalvarPreferencia();
            try
            {
                if (alvo is AlvoOficial && MinecraftLauncher.Aberto())
                {
                    var resp = MessageBox.Show(this,
                        "O Minecraft Launcher já está aberto. Ele precisa ser reaberto para mostrar o Galáxico atualizado.\n\nFechar e abrir de novo agora?",
                        "Galáxico", MessageBoxButtons.YesNo, MessageBoxIcon.Question);
                    if (resp != DialogResult.Yes) return;
                    status.Text = "Fechando o Minecraft Launcher…";
                    Refresh();
                    MinecraftLauncher.Fechar();
                    Thread.Sleep(800);
                }
                inst.Ctx.MemoriaMb = Memoria.Ler(op.Jogo);
                var curse = alvo as AlvoCurseForge;
                if (curse != null && curse.PrecisaReabrir(inst.Ctx))
                {
                    if (curse.JogoRodando())
                    {
                        MessageBox.Show(this, "Feche o Minecraft aberto pelo CurseForge e clique em Jogar de novo. A memória de " + inst.Ctx.Xmx + " só vale depois disso.",
                            "Galáxico", MessageBoxButtons.OK, MessageBoxIcon.Information);
                        return;
                    }
                    var resp = MessageBox.Show(this,
                        "O CurseForge está aberto com a configuração antiga. Ele precisa ser reaberto para usar " + inst.Ctx.Xmx + " de memória.\n\nFechar e abrir de novo agora?",
                        "Galáxico", MessageBoxButtons.YesNo, MessageBoxIcon.Question);
                    if (resp != DialogResult.Yes) return;
                    status.Text = "Fechando o CurseForge…";
                    Refresh();
                    curse.Fechar();
                }
                string erro = alvo.Abrir(inst.Ctx);
                if (erro != null)
                {
                    Falhar("Não deu para abrir o " + alvo.Nome, erro, null);
                    AdicionarLog(erro);
                    return;
                }
                status.Text = "Abrindo: " + alvo.Nome;
                status.ForeColor = Cores.Menta;
                detalhe.Text = alvo.Dica(inst.Ctx);
                AdicionarLog(alvo.Dica(inst.Ctx));
                // Fecha sozinho só quando o launcher já abre direto na instalação certa.
                if (alvo is AlvoOficial || alvo is AlvoPrism)
                {
                    Habilitar(false);
                    jogar.Text = "ABRINDO…";
                    var timer = new System.Windows.Forms.Timer { Interval = 2500 };
                    timer.Tick += delegate { timer.Stop(); Close(); };
                    timer.Start();
                }
            }
            catch (Exception e) { Falhar("Não deu para abrir o jogo", Erros.Explicar(e), e); }
        }

        void AbrirPasta()
        {
            try
            {
                Directory.CreateDirectory(op.Jogo);
                Process.Start("explorer.exe", "\"" + op.Jogo + "\"");
            }
            catch (Exception e) { Falhar("Não deu para abrir a pasta", Erros.Explicar(e), e); }
        }

        void AbrirRegistro()
        {
            if (registro == null)
            {
                registro = new Registro(textoRegistro.ToString(), k);
                registro.FormClosed += delegate { registro = null; };
                registro.Show(this);
            }
            registro.Activate();
        }
    }
}
