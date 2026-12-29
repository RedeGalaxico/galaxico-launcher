using System;
using System.Drawing;
using System.Drawing.Drawing2D;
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

    /// <summary>Bahnschrift para títulos e texto; Consolas para o registro. Em pixels, para seguir a mesma escala das medidas.</summary>
    static class Fontes
    {
        public static Font Texto(float pt, bool forte, float k)
        {
            return new Font("Bahnschrift", pt * k * 4 / 3, forte ? FontStyle.Bold : FontStyle.Regular, GraphicsUnit.Pixel);
        }

        public static Font Tecnica(float pt, float k) { return new Font("Consolas", pt * k * 4 / 3, GraphicsUnit.Pixel); }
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

    /// <summary>
    /// Base dos botões desenhados: mouse, Tab, Espaço, Enter, setas entre opções do mesmo grupo,
    /// foco visível e nome para leitores de tela. O realce do mouse dura 120 ms e o relógio para em seguida.
    /// </summary>
    abstract class Clicavel : Control, IButtonControl
    {
        protected readonly float k;
        protected bool sobre, apertado;
        protected double realce, brilho;
        readonly System.Windows.Forms.Timer anima = new System.Windows.Forms.Timer { Interval = 15 };
        static readonly bool Animar = Nativo.Animar();

        protected Clicavel(string texto, float k)
        {
            this.k = k;
            SetStyle(ControlStyles.AllPaintingInWmPaint | ControlStyles.OptimizedDoubleBuffer | ControlStyles.UserPaint |
                     ControlStyles.ResizeRedraw | ControlStyles.Selectable, true);
            SetStyle(ControlStyles.StandardDoubleClick, false);
            Text = texto;
            Cursor = Cursors.Hand;
            BackColor = Cores.Petroleo;
            TabStop = true;
            anima.Tick += delegate
            {
                double alvo = sobre && Enabled ? 1 : 0;
                realce = alvo > realce ? Math.Min(alvo, realce + 0.13) : Math.Max(alvo, realce - 0.13);
                brilho = Math.Max(0, brilho - 0.035);
                if (realce == alvo && brilho == 0) anima.Stop();
                Invalidate();
            };
        }

        protected int S(double n) { return (int)Math.Round(n * k); }

        protected void Mudou()
        {
            if (Animar && IsHandleCreated) anima.Start();
            else { realce = sobre && Enabled ? 1 : 0; brilho = 0; }
            Invalidate();
        }

        public DialogResult DialogResult { get; set; }
        public void NotifyDefault(bool padrao) { }
        public void PerformClick() { if (Enabled && Visible) OnClick(EventArgs.Empty); }

        protected override void OnMouseEnter(EventArgs e) { sobre = true; Mudou(); base.OnMouseEnter(e); }
        protected override void OnMouseLeave(EventArgs e) { sobre = apertado = false; Mudou(); base.OnMouseLeave(e); }
        protected override void OnMouseDown(MouseEventArgs e) { if (e.Button == MouseButtons.Left) { apertado = true; Focus(); Invalidate(); } base.OnMouseDown(e); }
        protected override void OnMouseUp(MouseEventArgs e) { apertado = false; Invalidate(); base.OnMouseUp(e); }
        protected override void OnClick(EventArgs e)
        {
            var mouse = e as MouseEventArgs;
            if (mouse == null || mouse.Button == MouseButtons.Left) base.OnClick(e);
        }
        protected override void OnGotFocus(EventArgs e) { Invalidate(); base.OnGotFocus(e); }
        protected override void OnLostFocus(EventArgs e) { apertado = false; Invalidate(); base.OnLostFocus(e); }
        protected override void OnChangeUICues(UICuesEventArgs e) { Invalidate(); base.OnChangeUICues(e); }
        protected override void OnTextChanged(EventArgs e) { Invalidate(); base.OnTextChanged(e); }
        protected override void OnEnabledChanged(EventArgs e) { if (!Enabled) sobre = apertado = false; Mudou(); base.OnEnabledChanged(e); }

        /// <summary>Opções do mesmo grupo respondem às setas.</summary>
        protected virtual bool Grupo { get { return false; } }

        protected override bool IsInputKey(Keys tecla)
        {
            return tecla == Keys.Enter || tecla == Keys.Space ||
                Grupo && (tecla == Keys.Left || tecla == Keys.Right || tecla == Keys.Up || tecla == Keys.Down) || base.IsInputKey(tecla);
        }

        protected override void OnKeyDown(KeyEventArgs e)
        {
            base.OnKeyDown(e);
            if (e.KeyCode == Keys.Enter || e.KeyCode == Keys.Space) { e.Handled = e.SuppressKeyPress = true; PerformClick(); }
            else if (Grupo && Parent != null)
            {
                int passo = e.KeyCode == Keys.Right || e.KeyCode == Keys.Down ? 1 : e.KeyCode == Keys.Left || e.KeyCode == Keys.Up ? -1 : 0;
                if (passo == 0) return;
                Control c = this;
                do { c = Parent.GetNextControl(c, passo > 0); }
                while (c != null && c != this && (c.GetType() != GetType() || !c.Enabled || !c.Visible));
                if (c != null) c.Focus();
                e.Handled = true;
            }
        }

        protected bool ComFoco { get { return Focused && ShowFocusCues; } }

        protected void Contorno(Graphics g, Rectangle r, Color cor)
        {
            using (var p = new Pen(cor, Math.Max(1, S(2)))) { p.Alignment = PenAlignment.Inset; g.DrawRectangle(p, r); }
        }

        protected virtual AccessibleRole Papel { get { return AccessibleRole.PushButton; } }
        protected virtual bool Marcado { get { return false; } }
        protected override AccessibleObject CreateAccessibilityInstance() { return new Acessivel(this); }

        sealed class Acessivel : ControlAccessibleObject
        {
            readonly Clicavel dono;
            public Acessivel(Clicavel c) : base(c) { dono = c; }
            public override AccessibleRole Role { get { return dono.Papel; } }
            public override string DefaultAction { get { return dono.Grupo ? "Escolher" : "Pressionar"; } }
            public override void DoDefaultAction() { dono.PerformClick(); }
            public override AccessibleStates State { get { return base.State | (dono.Marcado ? AccessibleStates.Checked : 0); } }
        }

        protected override void Dispose(bool disposing)
        {
            if (disposing) anima.Dispose();
            base.Dispose(disposing);
        }
    }

    /// <summary>Botão-placa com degrau de pixel. Principal = âmbar (acento); secundário = verde de espessura.</summary>
    class Botao : Clicavel
    {
        readonly bool principal;

        public Botao(string texto, bool principal, float k, float pt) : base(texto, k)
        {
            this.principal = principal;
            Font = Fontes.Texto(pt, true, k);
        }

        /// <summary>Um brilho curto quando o botão principal fica pronto.</summary>
        protected override void OnEnabledChanged(EventArgs e)
        {
            if (Enabled && principal) brilho = 1;
            base.OnEnabledChanged(e);
        }

        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics;
            g.Clear(BackColor);
            int d = S(4);
            Color cor, luz, sombra, texto;
            if (!Enabled) { cor = Cores.Placa; luz = Cores.PlacaLuz; sombra = Cores.Sombra; texto = Cores.Secundario; }
            else if (principal) { cor = Cores.Mistura(Cores.Ambar, Cores.Marfim, Math.Max(realce * 0.3, brilho * 0.7)); luz = Cores.Marfim; sombra = Cores.Cobre; texto = Cores.Petroleo; }
            else { cor = Cores.Mistura(Cores.VerdeFundo, Cores.VerdeSombra, realce * 0.5); luz = Cores.Mistura(Cores.VerdeSombra, Cores.VerdeMedio, realce); sombra = Cores.Sombra; texto = Cores.Marfim; }
            int desce = apertado ? Math.Max(1, d / 2) : 0;
            Pixel.Placa(g, new Rectangle(0, desce, Width - 1, Height - 1 - desce), d, cor, luz, sombra);
            if (ComFoco) Contorno(g, new Rectangle(d + S(1), d + S(1) + desce, Width - 2 * d - S(3), Height - 2 * d - S(3) - desce), texto);
            TextRenderer.DrawText(g, Text, Font, new Rectangle(0, desce, Width, Height - desce), texto,
                TextFormatFlags.HorizontalCenter | TextFormatFlags.VerticalCenter | TextFormatFlags.SingleLine);
        }
    }

    /// <summary>Ação secundária em texto, para não disputar atenção com o botão Jogar.</summary>
    sealed class Elo : Clicavel
    {
        public Elo(string texto, float k) : base(texto, k)
        {
            Font = Fontes.Texto(10, false, k);
            Size = new Size(TextRenderer.MeasureText(texto, Font).Width + S(8), S(28));
        }

        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics;
            g.Clear(BackColor);
            var cor = Enabled ? Cores.Mistura(Cores.Menta, Cores.Marfim, realce) : Cores.Inativo;
            const TextFormatFlags flags = TextFormatFlags.HorizontalCenter | TextFormatFlags.VerticalCenter | TextFormatFlags.SingleLine;
            TextRenderer.DrawText(g, Text, Font, ClientRectangle, cor, flags);
            using (var b = new SolidBrush(Cores.Mistura(BackColor, cor, 0.35 + 0.65 * realce)))
                g.FillRectangle(b, S(6), Height - S(5), Width - S(12), S(1));
            if (ComFoco) Contorno(g, new Rectangle(0, 0, Width - 1, Height - 1), Cores.Ambar);
        }
    }

    /// <summary>
    /// Uma das opções de qualidade. Compacta na tela principal; com descrição e requisito na primeira abertura.
    /// A marca quadrada diz qual está ligada sem depender só da cor.
    /// </summary>
    sealed class Opcao : Clicavel
    {
        public readonly string Nivel;
        readonly bool completa;
        readonly Font menor;
        bool ligada;
        public string Selo;

        public Opcao(string nivel, bool completa, float k) : base(Niveis.Nome(nivel), k)
        {
            Nivel = nivel;
            this.completa = completa;
            Font = Fontes.Texto(completa ? 13 : 12, true, k);
            menor = Fontes.Texto(10, false, k);
            AccessibleDescription = (Niveis.Descricao(nivel) + " " + Niveis.Requisito(nivel)).Trim();
        }

        public bool Ligada { get { return ligada; } set { if (ligada != value) { ligada = value; Invalidate(); } } }
        protected override bool Grupo { get { return true; } }
        protected override bool Marcado { get { return ligada; } }
        protected override AccessibleRole Papel { get { return AccessibleRole.RadioButton; } }

        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics;
            g.Clear(BackColor);
            int d = S(4);
            Color cor = ligada ? Cores.VerdeFundo : Cores.Mistura(Cores.Placa, Cores.PlacaLuz, realce);
            Color luz = ligada ? Cores.Menta : Cores.Mistura(Cores.PlacaLuz, Cores.VerdeSombra, realce);
            Color texto = Enabled || ligada ? Cores.Marfim : Cores.Secundario;
            if (!Enabled) { cor = Cores.Mistura(cor, Cores.Petroleo, 0.35); luz = Cores.Mistura(luz, Cores.Petroleo, 0.35); }
            Pixel.Placa(g, new Rectangle(0, 0, Width - 1, Height - 1), d, cor, luz, Cores.Sombra);
            if (ComFoco) Contorno(g, new Rectangle(d, d, Width - 2 * d - 1, Height - 2 * d - 1), Cores.Ambar);

            const TextFormatFlags linha = TextFormatFlags.VerticalCenter | TextFormatFlags.SingleLine | TextFormatFlags.NoPadding;
            int lado = S(12), largura = TextRenderer.MeasureText(g, Text, Font, Size, linha).Width;
            int x = completa ? S(16) : (Width - largura - lado - S(8)) / 2, meio = completa ? S(22) : Height / 2;
            Marca(g, new Rectangle(x, meio - lado / 2, lado, lado), cor);
            x += lado + S(8);
            TextRenderer.DrawText(g, Text, Font, new Rectangle(x, meio - S(14), Width - x, S(28)), texto, linha);
            if (!completa) return;
            if (!string.IsNullOrEmpty(Selo))
                TextRenderer.DrawText(g, Selo, menor, new Rectangle(x, meio - S(14), Width - x - S(16), S(28)), Cores.Ambar, linha | TextFormatFlags.Right);
            var corpo = new Rectangle(x, S(37), Width - x - S(12), S(18));
            TextRenderer.DrawText(g, Niveis.Descricao(Nivel), menor, corpo, Cores.Marfim, linha);
            corpo.Y += S(18);
            TextRenderer.DrawText(g, Niveis.Requisito(Nivel), menor, corpo, ligada ? Cores.Mistura(Cores.Secundario, Cores.Marfim, 0.6) : Cores.Secundario, linha);
        }

        void Marca(Graphics g, Rectangle r, Color fundo)
        {
            using (var b = new SolidBrush(ligada ? Cores.Ambar : Cores.Secundario)) g.FillRectangle(b, r);
            r.Inflate(-S(2), -S(2));
            using (var b = new SolidBrush(fundo)) g.FillRectangle(b, r);
            r.Inflate(-S(2), -S(2));
            if (ligada) using (var b = new SolidBrush(Cores.Ambar)) g.FillRectangle(b, r);
        }
    }

    /// <summary>
    /// Régua de progresso em degraus. Valor &lt; 0 = sem porcentagem (animada).
    /// O relógio só anda enquanto a barra se mexe; com as animações do Windows desligadas, ela salta direto.
    /// </summary>
    class Barra : Control
    {
        double valor, mostrado;
        float fase;
        readonly System.Windows.Forms.Timer anima = new System.Windows.Forms.Timer { Interval = 33 };
        static readonly bool Animar = Nativo.Animar();

        public Barra()
        {
            SetStyle(ControlStyles.AllPaintingInWmPaint | ControlStyles.OptimizedDoubleBuffer | ControlStyles.UserPaint | ControlStyles.ResizeRedraw, true);
            SetStyle(ControlStyles.Selectable, false);
            AccessibleName = "Progresso";
            AccessibleRole = AccessibleRole.ProgressBar;
            anima.Tick += delegate
            {
                if (valor < 0) fase = (fase + 0.025f) % 1.3f;
                else
                {
                    mostrado += (valor - mostrado) * 0.35;
                    if (Math.Abs(valor - mostrado) < 0.004) { mostrado = valor; anima.Stop(); }
                }
                Invalidate();
            };
        }

        public double Valor
        {
            get { return valor; }
            set
            {
                if (value < 0 && valor >= 0) fase = 0;
                if (valor < 0 || value < valor) mostrado = Math.Max(0, Math.Min(value, mostrado));
                valor = value;
                AccessibleDescription = valor < 0 ? "Em andamento" : (int)(valor * 100) + "%";
                if (Animar) anima.Start(); else mostrado = Math.Max(0, valor);
                Invalidate();
            }
        }

        protected override void OnVisibleChanged(EventArgs e)
        {
            if (!Visible) anima.Stop();
            base.OnVisibleChanged(e);
        }

        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics;
            g.Clear(BackColor);
            g.SmoothingMode = SmoothingMode.None;
            using (var b = new SolidBrush(Cores.PlacaLuz)) g.FillRectangle(b, 0, 0, Width, Height);

            const int passos = 40;
            float passo = Width / (float)passos;
            int vao = Math.Max(1, (int)(passo / 5));
            int ini = 0, fim = (int)Math.Round(passos * Math.Min(1, mostrado));
            if (valor < 0 && Animar)
            {
                ini = (int)((fase - 0.3f) * passos);
                fim = ini + (int)(passos * 0.3f);
            }
            using (var b = new SolidBrush(Cores.Menta))
            using (var base0 = new SolidBrush(Cores.Mistura(Cores.Menta, Cores.Petroleo, 0.35)))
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

    /// <summary>Janelas de apoio: mesma cor, título escuro e Esc para fechar.</summary>
    class Dialogo : Form
    {
        protected readonly float escala;
        protected int S(double n) { return (int)Math.Round(n * escala); }

        protected Dialogo(string titulo, int largura, int altura, float k)
        {
            var area = Screen.FromPoint(Cursor.Position).WorkingArea;
            escala = Math.Min(k, Math.Min((area.Height - 54F) / altura, (area.Width - 32F) / largura));
            Text = "Galáxico · " + titulo;
            AutoScaleMode = AutoScaleMode.None;
            BackColor = Cores.Petroleo;
            ForeColor = Cores.Marfim;
            Font = Fontes.Texto(10, false, escala);
            ClientSize = new Size(S(largura), S(altura));
            FormBorderStyle = FormBorderStyle.FixedDialog;
            MaximizeBox = MinimizeBox = false;
            ShowInTaskbar = false;
            StartPosition = FormStartPosition.CenterParent;
        }

        protected override void OnHandleCreated(EventArgs e)
        {
            base.OnHandleCreated(e);
            Nativo.TituloEscuro(Handle);
        }

        protected override bool ProcessDialogKey(Keys tecla)
        {
            if (tecla != Keys.Escape) return base.ProcessDialogKey(tecla);
            Close();
            return true;
        }

        protected Label Rotulo(string texto, int x, int y, int largura, int altura, float pt, bool forte, Color cor)
        {
            var l = new Label
            {
                Text = texto, UseMnemonic = false, Location = new Point(S(x), S(y)), Size = new Size(S(largura), S(altura)),
                Font = Fontes.Texto(pt, forte, escala), ForeColor = cor
            };
            Controls.Add(l);
            return l;
        }
    }
}
