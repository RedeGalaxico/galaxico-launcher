#!/usr/bin/env bash
# Executado somente no contêiner descartável do workflow.
set -euo pipefail
[[ -f /.dockerenv && -d /repo && -d /out ]]
pacman -Syu --noconfirm --needed --noprogressbar python tk xdg-utils desktop-file-utils sudo xorg-server-xvfb ttf-dejavu
useradd -m jogador
cd /home/jogador
install -d -o jogador -g jogador projeto
cp -r /repo/{build.py,pacote.json,linux,recursos} projeto/
install -Dm644 /repo/src/Recursos.cs projeto/src/Recursos.cs
cd projeto
sudo -Hu jogador python build.py --arch
pacote=(dist/galaxico-launcher-*-any.pkg.tar.zst)
[[ ${#pacote[@]} == 1 && -s ${pacote[0]} ]]
sudo pacman -U --noconfirm "${pacote[0]}"
pacman -Qkk galaxico-launcher
desktop-file-validate /usr/share/applications/br.com.redegalaxico.Launcher.desktop
cmp dist/GalaxicoLauncher-Linux.pyz /usr/bin/galaxico-launcher
sudo -Hu jogador galaxico-launcher --versao
sudo -Hu jogador mkdir -p /home/jogador/.tlauncher /home/jogador/.minecraft
sudo -Hu jogador touch /home/jogador/.tlauncher/tlauncher-2.0.properties
sudo -Hu jogador galaxico-launcher --listar | grep -F 'tlauncher · TLauncher'
if sudo -Hu jogador galaxico-launcher --instalar; then exit 1; fi
if sudo -Hu jogador galaxico-launcher --desinstalar; then exit 1; fi
Xvfb :97 -screen 0 1024x768x24 &
sleep 1
sudo -Hu jogador env DISPLAY=:97 python - <<'PY'
import runpy, tkinter as tk

def verificar(app):
    app.update()
    assert app.title() == "Galáxico Launcher"
    assert not any(w.winfo_ismapped() and w.cget("text") == "Instalar no menu"
                   for w in app.winfo_children() if isinstance(w, tk.Button))
    app.destroy()
    print("Janela validada no Arch Linux")

tk.Tk.mainloop = verificar
runpy.run_path("/usr/bin/galaxico-launcher", run_name="__main__")
PY
sudo -Hu jogador mkdir -p /home/jogador/.local/share/galaxico
sudo -Hu jogador touch /home/jogador/.local/share/galaxico/preferencias.json
pacman -R --noconfirm galaxico-launcher
[[ ! -e /usr/bin/galaxico-launcher && -f /home/jogador/.local/share/galaxico/preferencias.json ]]
cp "${pacote[0]}" /out/
cd /out
sha256sum *.pkg.tar.zst | tee SHA256SUMS
