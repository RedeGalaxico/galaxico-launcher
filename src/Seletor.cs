using System;
using System.Drawing;
using System.Windows.Forms;

namespace Galaxico.Launcher
{
    // Mantém a lista, a navegação por teclado e a acessibilidade do ComboBox nativo.
    sealed class Seletor : ComboBox
    {
        internal sealed class Opcao
        {
            internal readonly string Nome, Detalhe;

            internal Opcao(string nome, string detalhe)
            {
                Nome = nome;
                Detalhe = detalhe;
            }

            public override string ToString() { return Detalhe == "" ? Nome : Nome + " · " + Detalhe; }
        }

        readonly float escala;
        bool sobre;
        int S(int n) { return Math.Max(1, (int)Math.Round(n * escala)); }

        public Seletor(string nome, float k)
        {
            escala = k;
            AccessibleName = nome;
            DropDownStyle = ComboBoxStyle.DropDownList;
            DrawMode = DrawMode.OwnerDrawFixed;
            FlatStyle = FlatStyle.Flat;
            Font = Fontes.Texto(10.5F, false, k);
            BackColor = Cores.Placa;
            ForeColor = Cores.Marfim;
            ItemHeight = Math.Max(S(26), Font.Height + S(6));
            Cursor = Cursors.Hand;
            SetStyle(ControlStyles.UserPaint | ControlStyles.AllPaintingInWmPaint |
                     ControlStyles.OptimizedDoubleBuffer | ControlStyles.ResizeRedraw, true);
            MouseEnter += delegate { sobre = true; Invalidate(); };
            MouseLeave += delegate { sobre = false; Invalidate(); };
            GotFocus += delegate { Invalidate(); };
            LostFocus += delegate { Invalidate(); };
            DropDown += delegate { Invalidate(); };
            DropDownClosed += delegate { Invalidate(); };
            SelectedIndexChanged += delegate { Invalidate(); };
        }

        void Texto(Graphics g, object item, Rectangle r, Color cor, Color corDetalhe)
        {
            r.Inflate(-S(11), 0);
            if (r.Width <= 0) return;
            const TextFormatFlags flags = TextFormatFlags.NoPrefix | TextFormatFlags.VerticalCenter |
                TextFormatFlags.SingleLine | TextFormatFlags.EndEllipsis | TextFormatFlags.NoPadding;
            var opcao = item as Opcao;
            if (opcao == null || opcao.Detalhe == "") {
                TextRenderer.DrawText(g, item == null ? "…" : GetItemText(item), Font, r, cor, flags);
                return;
            }
            var disponivel = new Size(r.Width, r.Height);
            int largura = TextRenderer.MeasureText(g, opcao.Detalhe, Font, disponivel,
                flags & ~TextFormatFlags.EndEllipsis).Width + S(3);
            largura = Math.Min(largura, r.Width / 2);
            var detalhe = new Rectangle(r.Right - largura, r.Top, largura, r.Height);
            r.Width = Math.Max(0, r.Width - largura - S(8));
            TextRenderer.DrawText(g, opcao.Nome, Font, r, cor, flags);
            TextRenderer.DrawText(g, opcao.Detalhe, Font, detalhe, corDetalhe, flags | TextFormatFlags.Right);
        }

        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics;
            bool aberto = DroppedDown;
            bool realce = Enabled && (Focused || aberto);
            int d = S(3), b = S(1), a = Width - S(34), u = S(2);
            g.Clear(Cores.Petroleo);
            Color borda = !Enabled ? Cores.PlacaLuz : realce ? Cores.Ambar :
                sobre ? Cores.Menta : Cores.VerdeSombra;
            Color fundo = Enabled && sobre ? Cores.PlacaLuz : Cores.Placa;
            using (var p = new SolidBrush(borda))
                g.FillPolygon(p, Pixel.Degrau(ClientRectangle, d));
            var caixa = ClientRectangle;
            caixa.Inflate(-b, -b);
            using (var p = new SolidBrush(fundo))
                g.FillPolygon(p, Pixel.Degrau(caixa, d));
            using (var p = new SolidBrush(!Enabled ? Cores.PlacaLuz : aberto ? Cores.Ambar : Cores.VerdeFundo))
                g.FillPolygon(p, Pixel.Degrau(new Rectangle(a, b, Width-a-b, Height-2*b), d));
            using (var p = new SolidBrush(!Enabled ? Cores.Inativo : aberto ? Cores.Petroleo : Cores.Menta))
                for (int i = 0; i < 3; i++) {
                    int w = (5-2*i)*u, y = (Height-3*u)/2 + (aberto ? 2-i : i)*u;
                    g.FillRectangle(p, (Width+a-w)/2, y, w, u);
                }
            Texto(g, SelectedItem, new Rectangle(0, 0, a, Height),
                Enabled ? Cores.Marfim : Cores.Secundario, Cores.Secundario);
        }

        protected override void OnDrawItem(DrawItemEventArgs e)
        {
            if (e.Index < 0 || e.Index >= Items.Count) return;
            bool destaque = (e.State & DrawItemState.Selected) != 0;
            var r = e.Bounds;
            using (var p = new SolidBrush(destaque ? Cores.VerdeFundo : Cores.Placa))
                e.Graphics.FillRectangle(p, r);
            if (destaque)
                using (var p = new SolidBrush(Cores.Ambar))
                    e.Graphics.FillRectangle(p, r.X, r.Y, S(3), r.Height);
            Texto(e.Graphics, Items[e.Index], r, destaque ? Cores.Menta : Cores.Marfim,
                destaque ? Cores.Menta : Cores.Secundario);
        }
    }
}
