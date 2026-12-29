#!/usr/bin/env python3
"""One-click QA wrapper around the existing launcher's ordinary Start Game path.
No speed modification, client patch changes, input simulation, or new binary downloads.
"""
import os
import sys
from pathlib import Path

def main():
    from gclauncher import ui, paths, runner, patch, news, updater
    from gclauncher.config import Config
    from PySide6.QtCore import QTimer
    from PySide6.QtGui import QFont,QIcon
    from PySide6.QtWidgets import QApplication
    cfg=Config()
    servers=cfg.servers()
    qa=[s for s in servers if s.name=="Teyvat Story QA" and s.host in ("127.1","127.0.0.1","localhost") and s.port==8089 and not s.secure]
    if len(servers)!=1 or len(qa)!=1 or cfg.get("active_server")!="Teyvat Story QA":
        print("QA profile is not the expected local-only server; refusing launch.",file=sys.stderr);return 2
    if cfg.get("setup_done")!="1" or cfg.get("mods_enabled")!="0" or cfg.get("patch_source")!="file":
        print("QA profile is not preconfigured; refusing downloads/modification.",file=sys.stderr);return 2
    proton=Path(cfg.get("proton") or "/nonexistent")
    file=Path(cfg.get("patch_file") or "/nonexistent")
    if not proton.is_dir() or not file.is_file() or not patch.find_game_exe(cfg.game_dir) or runner.missing():
        print("Existing game/runner/launcher component missing; no download was started.",file=sys.stderr);return 2
    ver=patch.game_version(cfg.game_dir)
    if ver and str(ver)!="7.3.0":
        print("The installed client is not the pinned 7.3.0 build.",file=sys.stderr);return 2
    if "--check" in sys.argv:
        print("QA_AUTOLAUNCH_PREFLIGHT_PASS");return 0
    # Launcher-only convenience: skip optional online news/updater checks. Retain the stock
    # local component validation, game start method, process watcher and restoration behavior.
    news.fetch_story=news.cached_story
    news.fetch=news.cached_news
    updater.check=lambda:None
    updater.desktop_integrated=lambda:True
    paths.ensure_dirs()
    app=QApplication([])
    app.setApplicationName(ui.APP_NAME);app.setDesktopFileName("gclauncher")
    app.setStyle("Fusion");app.setPalette(ui._dark_palette())
    if paths.ICON.is_file():app.setWindowIcon(QIcon(str(paths.ICON)))
    app.setFont(QFont(app.font().family(),10))
    app.setProperty("accent",cfg.get("accent"));app.setStyleSheet(ui.build_style(cfg.get("accent")))
    ui.install_qt_translation(app,ui.i18n.set_language(cfg.get("language")))
    class QAWindow(ui.MainWindow):
        def __init__(self,cfg):
            super().__init__(cfg)
            self.qa_wait=0;self.qa_timer=QTimer(self)
            self.qa_timer.setInterval(250);self.qa_timer.timeout.connect(self.qa_try_start);self.qa_timer.start()
        def qa_try_start(self):
            self.qa_wait+=1
            srv=self.current_server()
            if not srv or srv.name!="Teyvat Story QA" or srv.host not in ("127.1","127.0.0.1","localhost") or srv.port!=8089 or srv.secure:
                self.qa_timer.stop();app.exit(2);return
            if self.proc or self._launching:
                self.qa_timer.stop();return
            if self.patch_info and self.server_online is True and self.play.isEnabled() and self._launch_action is None:
                self.qa_timer.stop()
                self.on_launch_clicked()
                return
            if self.qa_wait>=240:
                self.qa_timer.stop();print("QA launcher did not become ready.",file=sys.stderr);app.exit(3)
        def _launch_failed(self,msg):
            super()._launch_failed(msg)
            print("QA game launch failed.",file=sys.stderr);app.exit(4)
        def poll_game(self):
            was=self.proc is not None
            exitcode=self.proc.poll() if was else None
            super().poll_game()
            if was and self.proc is None:
                # Stock poll_game has already restored the original local game files.
                print(f"QA_GAME_EXITED code={exitcode}",flush=True)
                QTimer.singleShot(0,app.quit)
    win=QAWindow(cfg);win.show()
    return app.exec()
if __name__=="__main__":raise SystemExit(main())

