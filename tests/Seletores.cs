// Compile com as fontes do launcher usando /main:Galaxico.Launcher.TesteSeletores.
using System;
using System.Linq;
using System.Windows.Forms;

namespace Galaxico.Launcher
{
    static class TesteSeletores
    {
        [STAThread]
        static void Main()
        {
            Application.EnableVisualStyles();
            foreach (float escala in new[] { 1f, 1.25f, 1.5f, 2f })
            {
                using (var tela = new Qualidade(".", escala))
                {
                    tela.ShowInTaskbar = false;
                    tela.StartPosition = FormStartPosition.Manual;
                    tela.Location = new System.Drawing.Point(-4000, -3000);
                    tela.Show();
                    var campos = tela.Controls.OfType<Seletor>().ToArray();
                    if (campos.Length != 3) throw new Exception("Esperados três seletores de qualidade.");
                    foreach (var campo in campos)
                    {
                        if (tela.Controls.OfType<Label>().Any(l => l.Bounds.IntersectsWith(campo.Bounds)))
                            throw new Exception("Rótulo sobre " + campo.AccessibleName + " na escala " + escala);
                        campo.DroppedDown = true;
                        Application.DoEvents();
                        if (!campo.DroppedDown || campo.Height < campo.Font.Height)
                            throw new Exception("Lista ou campo cortado em " + campo.AccessibleName);
                        campo.DroppedDown = false;
                    }
                    campos[0].SelectedIndex = 1;
                    campos[1].SelectedIndex = 3;
                    campos[2].SelectedIndex = 0;
                    if (!tela.Controls.OfType<Label>().Any(l => l.Text.Contains("Agulha em baixa")
                            && l.Text.Contains("Vaga-Lume em média")))
                        throw new Exception("Falha ao seguir o nível geral.");
                    tela.Close();
                }
            }
            Console.WriteLine("Seletores de qualidade validados em quatro escalas.");
        }
    }
}
