using System;
using System.Diagnostics;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.IO;
using System.Threading;
using System.Windows.Forms;

namespace Galaxico.Launcher
{
    /// <summary>
    /// Paleta da identidade visual do Galáxico (⬜ SOCIAL MEDIA\⬜ NOVA IDENTIDADE).
    /// Os oito primeiros são os oficiais; os outros são tons de petróleo e marfim derivados para a interface.
    /// </summary>
    static class Cores
    {
        public static readonly Color Petroleo = Hex(0x071519);     // fundos
        public static readonly Color Marfim = Hex(0xfff1d5);       // neve e texto
        public static readonly Color Menta = Hex(0x78f5b1);        // bloco
        public static readonly Color Ambar = Hex(0xffbe53);        // anel e acento
        public static readonly Color VerdeMedio = Hex(0x45cf98);   // base do bloco
        public static readonly Color VerdeSombra = Hex(0x2a9f7c);  // sob a neve
        public static readonly Color VerdeFundo = Hex(0x0f5f53);   // espessura
        public static readonly Color Cobre = Hex(0xcf7f2a);        // sombra do âmbar

        public static readonly Color Placa = Hex(0x0c2126);
        public static readonly Color PlacaLuz = Hex(0x163a40);
        public static readonly Color Poco = Hex(0x040e11);
        public static readonly Color Sombra = Hex(0x03090b);
        public static readonly Color Secundario = Hex(0xb5af9d);   // marfim a 70% sobre petróleo
        public static readonly Color Inativo = Hex(0x4f5d5c);

        static Color Hex(int v) { return Color.FromArgb((v >> 16) & 255, (v >> 8) & 255, v & 255); }

        public static Color Mistura(Color a, Color b, double t)
        {
            return Color.FromArgb((int)(a.R + (b.R - a.R) * t), (int)(a.G + (b.G - a.G) * t), (int)(a.B + (b.B - a.B) * t));
        }
    }

    /// <summary>Bahnschrift para títulos e texto; Consolas para legendas técnicas.</summary>
    static class Fontes
    {
        public static Font Texto(float pt, bool forte)
        {
            return new Font("Bahnschrift", pt, forte ? FontStyle.Bold : FontStyle.Regular);
        }

        public static Font Tecnica(float pt) { return new Font("Consolas", pt); }
    }

    /// <summary>Placas com canto em degrau de pixel e relevo de 1 px, no espírito das letras do logo.</summary>
    static class Pixel
    {
        public static Point[] Degrau(Rectangle r, int d)
        {
            int x = r.X, y = r.Y, w = r.Right, h = r.Bottom;
            return new[]
            {
                new Point(x + d, y), new Point(w - d, y), new Point(w - d, y + d), new Point(w, y + d),
                new Point(w, h - d), new Point(w - d, h - d), new Point(w - d, h), new Point(x + d, h),
                new Point(x + d, h - d), new Point(x, h - d), new Point(x, y + d), new Point(x + d, y + d)
            };
        }

        public static void Placa(Graphics g, Rectangle r, int d, Color cor, Color luz, Color sombra)
        {
            g.SmoothingMode = SmoothingMode.None;
            g.PixelOffsetMode = PixelOffsetMode.Half;
            int u = Math.Max(1, d / 2);
            using (var b = new SolidBrush(sombra)) g.FillPolygon(b, Degrau(r, d));
            using (var b = new SolidBrush(luz)) g.FillPolygon(b, Degrau(new Rectangle(r.X, r.Y, r.Width, r.Height - u), d));
            using (var b = new SolidBrush(cor)) g.FillPolygon(b, Degrau(new Rectangle(r.X, r.Y + u, r.Width, r.Height - 2 * u), d));
        }
    }

    class Janela : Form
    {
        readonly Opcoes op;
        readonly float k;
        Instalador inst;
        bool ocupado;

        readonly Image logo;
        readonly Font fonteSub;
        string subtitulo = "Minecraft · Fabric · atualização automática";

        readonly Label status, detalhe;
        readonly Barra barra;
        readonly TextBox registro;
        readonly Botao jogar, pasta, verificar;
        readonly ComboBox abrirCom;
        readonly Rectangle cartao, poco, areaLogo;

        int S(int v) { return (int)Math.Round(v * k); }

        public Janela(Opcoes op)
        {
            this.op = op;
            AutoScaleMode = AutoScaleMode.None;
            using (var g = CreateGraphics()) k = g.DpiX / 96f;

            SuspendLayout();
            Text = "Galáxico";
            ClientSize = new Size(S(560), S(482));
            FormBorderStyle = FormBorderStyle.FixedSingle;
            MaximizeBox = false;
            StartPosition = FormStartPosition.CenterScreen;
            BackColor = Cores.Petroleo;
            ForeColor = Cores.Marfim;
            Font = Fontes.Texto(10F, false);
            DoubleBuffered = true;
            try { Icon = Icon.ExtractAssociatedIcon(Application.ExecutablePath); } catch { }

            logo = Recurso.Imagem("Galaxico.cabecalho.png");
            fonteSub = Fontes.Texto(10F, false);
            int altLogo = S(80);
            int largLogo = logo == null ? 0 : (int)Math.Round(logo.Width * altLogo / (double)logo.Height);
            areaLogo = new Rectangle(S(24), S(22), largLogo, altLogo);

            cartao = new Rectangle(S(24), S(140), S(512), S(80));
            poco = new Rectangle(S(24), S(232), S(512), S(120));

            status = new Label { Text = "Abrindo…", AutoSize = false, Location = new Point(S(40), S(150)), Size = new Size(S(480), S(26)), Font = Fontes.Texto(12.5F, true), ForeColor = Cores.Marfim, BackColor = Cores.Placa };
            barra = new Barra { Location = new Point(S(40), S(180)), Size = new Size(S(480), S(8)), BackColor = Cores.Placa };
            detalhe = new Label { Text = "", AutoSize = false, Location = new Point(S(40), S(192)), Size = new Size(S(480), S(20)), ForeColor = Cores.Secundario, BackColor = Cores.Placa, AutoEllipsis = true };

            registro = new TextBox
            {
                Multiline = true, ReadOnly = true, BorderStyle = BorderStyle.None, ScrollBars = ScrollBars.Vertical,
                BackColor = Cores.Poco, ForeColor = Cores.Secundario, Font = Fontes.Tecnica(8.75F), TabStop = false,
                Location = new Point(poco.X + S(14), poco.Y + S(10)), Size = new Size(poco.Width - S(20), poco.Height - S(20))
            };

            jogar = new Botao("JOGAR", true) { Location = new Point(S(24), S(414)), Size = new Size(S(166), S(48)), Font = Fontes.Texto(11.5F, true) };
            pasta = new Botao("Abrir pasta", false) { Location = new Point(S(322), S(414)), Size = new Size(S(106), S(48)), Font = Fontes.Texto(10.5F, true) };
            verificar = new Botao("Verificar", false) { Location = new Point(S(438), S(414)), Size = new Size(S(98), S(48)), Font = Fontes.Texto(10.5F, true) };
            jogar.Enabled = false;

            var qualidade = new Botao("Qualidade", false) { Location = new Point(S(200), S(414)), Size = new Size(S(112), S(48)), Font = Fontes.Texto(10.5F, true) };
            qualidade.Click += delegate {
                if (ocupado) return;
                try {
                    using (var janela = new Qualidade(op.Jogo, k))
                        if (janela.ShowDialog(this) == DialogResult.OK) Iniciar();
                } catch (Exception erro) { MessageBox.Show(this, erro.Message, "Qualidade"); }
            };
            jogar.Click += delegate { Jogar(); };
            pasta.Click += delegate { AbrirPasta(); };
            verificar.Click += delegate { Iniciar(true); };

            abrirCom = new Seletor("Jogar com", k)
            {
                Location = new Point(S(116), S(368)), Width = S(420), Enabled = false
            };
            abrirCom.SelectionChangeCommitted += delegate { SalvarPreferencia(); };

            Controls.AddRange(new Control[] { status, barra, detalhe, registro, abrirCom, jogar, qualidade, pasta, verificar });
            ResumeLayout(false);
            Shown += delegate { Iniciar(); };
            KeyPreview = true;
            KeyDown += (s, e) => { if (e.KeyCode == Keys.Enter && !abrirCom.DroppedDown && jogar.Enabled) Jogar(); };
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
            int d = S(4);

            if (logo != null)
            {
                g.InterpolationMode = InterpolationMode.HighQualityBicubic;
                g.PixelOffsetMode = PixelOffsetMode.HighQuality;
                g.DrawImage(logo, areaLogo);
            }
            TextRenderer.DrawText(g, subtitulo, fonteSub, new Point(S(26), S(108)), Cores.Secundario);
            TextRenderer.DrawText(g, "Jogar com", Fontes.Texto(10.5F, true), new Point(S(24), S(372)), Cores.Marfim);

            // Régua sob o cabeçalho: espessura verde com o acento âmbar do anel.
            g.SmoothingMode = SmoothingMode.None;
            using (var b = new SolidBrush(Cores.VerdeFundo)) g.FillRectangle(b, S(24), S(128), S(512), Math.Max(1, S(2)));
            using (var b = new SolidBrush(Cores.Ambar)) g.FillRectangle(b, S(24), S(128), S(56), Math.Max(1, S(2)));

            Pixel.Placa(g, cartao, d, Cores.Placa, Cores.PlacaLuz, Cores.Sombra);
            Pixel.Placa(g, poco, d, Cores.Poco, Cores.Sombra, Cores.PlacaLuz);
        }

        void Ui(Action a)
        {
            if (IsDisposed || !IsHandleCreated) return;
            try { BeginInvoke(a); } catch (InvalidOperationException) { }
        }

        void AdicionarLog(string s)
        {
            if (registro.TextLength > 0) registro.AppendText(Environment.NewLine);
            registro.AppendText(s);
        }

        void Iniciar(bool manual = false)
        {
            if (ocupado) return;
            ocupado = true;
            jogar.Enabled = false;
            verificar.Enabled = false;
            status.ForeColor = Cores.Marfim;
            detalhe.Text = "";
            barra.Cor = Cores.Menta;
            barra.Valor = -1;
            registro.Clear();

            inst = new Instalador(op, manual);
            inst.AoLog += s => Ui(() => AdicionarLog(s));
            inst.AoEtapa += (s, p) => Ui(() => { status.Text = s; barra.Valor = p; });
            var t = new Thread(() =>
            {
                Resultado r = inst.Sincronizar();
                Ui(() => Terminou(r));
            });
            t.IsBackground = true;
            t.Start();
        }

        void Terminou(Resultado r)
        {
            ocupado = false;
            verificar.Enabled = true;
            switch (r)
            {
                case Resultado.Reiniciar:
                    Close();
                    return;
                case Resultado.Falha:
                    status.Text = "Não deu certo";
                    status.ForeColor = Cores.Ambar;
                    detalhe.Text = inst.Erro ?? "Veja o registro abaixo.";
                    barra.Cor = Cores.Cobre;
                    barra.Valor = 1;
                    jogar.Enabled = false;
                    return;
                default:
                    if (inst.Subtitulo != null) { subtitulo = inst.Subtitulo; Invalidate(); }
                    detalhe.Text = inst.Resumo ?? "";
                    barra.Cor = r == Resultado.Offline ? Cores.Ambar : Cores.Menta;
                    barra.Valor = 1;
                    jogar.Enabled = true;
                    PreencherLaunchers();
                    return;
            }
        }

        string ArquivoPreferencias { get { return Path.Combine(op.Jogo, "launcher", "preferencias.json"); } }

        void PreencherLaunchers()
        {
            string escolhido = "oficial";
            try
            {
                if (File.Exists(ArquivoPreferencias))
                    escolhido = Json.Str(Json.Objeto(File.ReadAllText(ArquivoPreferencias)), "abrirCom", "oficial");
            }
            catch { }
            abrirCom.Items.Clear();
            foreach (var a in inst.Alvos)
                if (a.Presente()) abrirCom.Items.Add(a);
            abrirCom.SelectedIndex = 0;
            for (int i = 0; i < abrirCom.Items.Count; i++)
                if (((Alvo)abrirCom.Items[i]).Id == escolhido) abrirCom.SelectedIndex = i;
            abrirCom.Enabled = true;
        }

        void SalvarPreferencia()
        {
            var a = abrirCom.SelectedItem as Alvo;
            if (a == null) return;
            try
            {
                var d = new System.Collections.Generic.Dictionary<string, object>();
                d["abrirCom"] = a.Id;
                File.WriteAllText(ArquivoPreferencias, Json.Escrever(d), Utf8.SemBom);
            }
            catch { }
        }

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
                        "O Minecraft Launcher está aberto. Ele só mostra a instalação Galáxico atualizada depois de reaberto.\n\nFechar e abrir de novo agora?",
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
                    status.Text = "Não deu para abrir o " + alvo.Nome;
                    status.ForeColor = Cores.Ambar;
                    detalhe.Text = erro;
                    AdicionarLog(erro);
                    return;
                }
                status.Text = "Abrindo: " + alvo.Nome;
                detalhe.Text = alvo.Dica(inst.Ctx);
                AdicionarLog(alvo.Dica(inst.Ctx));
                // Fecha sozinho só quando o launcher já abre direto na instalação certa.
                if (alvo is AlvoOficial || alvo is AlvoPrism)
                {
                    jogar.Enabled = false;
                    var timer = new System.Windows.Forms.Timer { Interval = 2500 };
                    timer.Tick += delegate { timer.Stop(); Close(); };
                    timer.Start();
                }
            }
            catch (Exception e)
            {
                status.Text = "Não deu certo";
                status.ForeColor = Cores.Ambar;
                detalhe.Text = e.Message;
                AdicionarLog("ERRO: " + e);
            }
        }

        void AbrirPasta()
        {
            try
            {
                Directory.CreateDirectory(op.Jogo);
                Process.Start("explorer.exe", "\"" + op.Jogo + "\"");
            }
            catch (Exception e) { AdicionarLog("ERRO: " + e.Message); }
        }
    }

    /// <summary>Botão-placa com degrau de pixel. Principal = âmbar (acento); secundário = verde de espessura.</summary>
    class Botao : Control
    {
        readonly bool principal;
        bool sobre, apertado;

        public Botao(string texto, bool principal)
        {
            this.principal = principal;
            Text = texto;
            Cursor = Cursors.Hand;
            SetStyle(ControlStyles.AllPaintingInWmPaint | ControlStyles.OptimizedDoubleBuffer | ControlStyles.UserPaint | ControlStyles.ResizeRedraw, true);
            BackColor = Cores.Petroleo;
        }

        protected override void OnMouseEnter(EventArgs e) { sobre = true; Invalidate(); base.OnMouseEnter(e); }
        protected override void OnMouseLeave(EventArgs e) { sobre = apertado = false; Invalidate(); base.OnMouseLeave(e); }
        protected override void OnMouseDown(MouseEventArgs e) { apertado = true; Invalidate(); base.OnMouseDown(e); }
        protected override void OnMouseUp(MouseEventArgs e) { apertado = false; Invalidate(); base.OnMouseUp(e); }
        protected override void OnEnabledChanged(EventArgs e) { Invalidate(); base.OnEnabledChanged(e); }

        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics;
            g.Clear(BackColor);
            int d = Math.Max(2, (int)Math.Round(Height / 12.0));
            Color cor, luz, sombra, texto;
            if (!Enabled) { cor = Cores.Placa; luz = Cores.PlacaLuz; sombra = Cores.Sombra; texto = Cores.Inativo; }
            else if (principal) { cor = sobre ? Cores.Mistura(Cores.Ambar, Cores.Marfim, 0.3) : Cores.Ambar; luz = Cores.Marfim; sombra = Cores.Cobre; texto = Cores.Petroleo; }
            else { cor = sobre ? Cores.VerdeSombra : Cores.VerdeFundo; luz = sobre ? Cores.VerdeMedio : Cores.VerdeSombra; sombra = Cores.Sombra; texto = Cores.Marfim; }
            int desce = apertado ? Math.Max(1, d / 2) : 0;
            Pixel.Placa(g, new Rectangle(0, desce, Width - 1, Height - 1 - desce), d, cor, luz, sombra);
            TextRenderer.DrawText(g, Text, Font, new Rectangle(0, desce, Width, Height - desce), texto,
                TextFormatFlags.HorizontalCenter | TextFormatFlags.VerticalCenter | TextFormatFlags.SingleLine);
        }
    }

    /// <summary>Régua de progresso em degraus. Valor &lt; 0 = sem porcentagem (animada).</summary>
    class Barra : Control
    {
        double valor;
        float fase;
        public Color Cor = Cores.Menta;
        readonly System.Windows.Forms.Timer anima = new System.Windows.Forms.Timer { Interval = 16 };

        public Barra()
        {
            SetStyle(ControlStyles.AllPaintingInWmPaint | ControlStyles.OptimizedDoubleBuffer | ControlStyles.UserPaint | ControlStyles.ResizeRedraw, true);
            anima.Tick += delegate { fase = (fase + 0.012f) % 1.3f; Invalidate(); };
        }

        public double Valor
        {
            get { return valor; }
            set
            {
                valor = value;
                if (valor < 0) { if (!anima.Enabled) { fase = 0; anima.Start(); } }
                else anima.Stop();
                Invalidate();
            }
        }

        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics;
            g.Clear(BackColor);
            g.SmoothingMode = SmoothingMode.None;
            using (var b = new SolidBrush(Cores.Sombra)) g.FillRectangle(b, 0, 0, Width, Height);

            const int passos = 40;
            float passo = Width / (float)passos;
            int vao = Math.Max(1, (int)(passo / 5));
            int ini, fim;
            if (valor < 0)
            {
                ini = (int)((fase - 0.3f) * passos);
                fim = ini + (int)(passos * 0.3f);
            }
            else { ini = 0; fim = (int)Math.Round(passos * Math.Min(1, valor)); }
            using (var b = new SolidBrush(Cor))
            using (var base0 = new SolidBrush(Cores.Mistura(Cor, Cores.Petroleo, 0.35)))
                for (int i = Math.Max(0, ini); i < Math.Min(passos, fim); i++)
                {
                    int x = (int)(i * passo);
                    int w = Math.Max(1, (int)((i + 1) * passo) - x - vao);
                    g.FillRectangle(b, x, 0, w, Height);
                    g.FillRectangle(base0, x, Height - Math.Max(1, Height / 3), w, Math.Max(1, Height / 3));
                }
        }

        protected override void Dispose(bool disposing)
        {
            if (disposing) anima.Dispose();
            base.Dispose(disposing);
        }
    }
}
