#!/usr/bin/env python3
"""Prepare a fresh, non-live Teyvat human-QA server/profile from existing local components."""
import argparse, configparser, hashlib, json, os, pathlib, secrets, shutil, subprocess
def sha(p):
    h=hashlib.sha256()
    with p.open("rb") as f:
        for b in iter(lambda:f.read(1024*1024),b""):h.update(b)
    return h.hexdigest()
def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument("runtime",type=pathlib.Path);p.add_argument("qa_overlay",type=pathlib.Path);p.add_argument("monitor",type=pathlib.Path);p.add_argument("--commit",required=True);a=p.parse_args()
    r=a.runtime.resolve();target=r/"human-story-qa";srv=target/"server";lc=target/"launcher"
    if target.exists() or target.is_symlink():raise SystemExit("QA profile already exists; do not overwrite")
    base=r/"server-candidate"/"grasscutter-7.3.0.jar";play=r/"teyvat-playtest-fixes-overlay.jar";stock=r/"server-upstream"/"grasscutter-7.3.0-15"/"data"
    for x in (base,play,a.qa_overlay,a.monitor,stock,r/"resource-pack-6adf030"/"resources",r/"launcher"/"isolated-config"/"gclauncher"/"config.ini",r/"launcher"/"isolated-data"/"umu"/"steamrt4"):
        if not x.exists():raise SystemExit("required local component missing")
    if len(a.commit)!=40 or any(c not in "0123456789abcdef" for c in a.commit):raise SystemExit("invalid commit")
    target.mkdir(mode=0o700);srv.mkdir(mode=0o700);lc.mkdir(mode=0o700)
    for x in ("mongo","sessions","tools"): (target/x).mkdir(mode=0o700)
    for x in ("logs","plugins"): (srv/x).mkdir(mode=0o700)
    shutil.copytree(stock,srv/"data",symlinks=True)
    mappings=r/"server-candidate"/"data"/"gacha"/"mappings.js"
    if mappings.is_file():
        (srv/"data/gacha").mkdir();shutil.copyfile(mappings,srv/"data/gacha/mappings.js")
    shutil.copytree(r/"server-candidate"/"rewards",srv/"rewards",symlinks=True)
    (srv/"resources").symlink_to(r/"resource-pack-6adf030"/"resources",target_is_directory=True)
    shutil.copyfile(a.qa_overlay,target/"qa-overlay.jar")
    shutil.copyfile(a.monitor,target/"tools"/"teyvat_qa_monitor.py")
    config=json.loads((r/"server-candidate"/"config.json").read_text())
    for k in ("server","game"):config["databaseInfo"][k]={"connectionUri":"mongodb://127.0.0.1:27113","collection":"teyvat_human_story_qa"}
    config["account"]={"autoCreate":False,"webRegistration":False,"defaultPermissions":[],"maxPlayer":1}
    for k,port in (("http",8089),("game",22102)):config["server"][k].update(bindAddress="127.0.0.1",accessAddress="127.0.0.1",bindPort=port,accessPort=port)
    game=config["server"]["game"]
    game.update(enableConsole=True,logPackets="NONE",isShowPacketPayload=False,isShowPacketRawFields=False,isShowLoopPackets=False)
    game["gameOptions"]={"questing":{"enabled":True},"newAccountIntro":{"enabled":True},"disableCutscenes":False,"unlockAllOpenStatesOnLogin":False,"storyKeys":0}
    game["joinOptions"]={"welcomeMessage":"Teyvat local story QA","welcomeMail":{"title":"Teyvat local QA","content":"Separate story test profile.","sender":"Teyvat QA","items":[]},"extraWelcomeMails":[]}
    (srv/"config.json").write_text(json.dumps(config,indent=2)+"\n")
    old=r/"launcher"/"isolated-config"/"gclauncher"/"config.ini"
    cfg=configparser.ConfigParser(interpolation=None);cfg.read(old)
    new=configparser.ConfigParser(interpolation=None);new["launcher"]=dict(cfg["launcher"])
    new["launcher"].update(active_server="Teyvat Story QA",local_server_dir=str(srv),prefix=str(lc/"data"/"prefix"),background_online="0",mods_enabled="0",active_profile="")
    new["server.Teyvat Story QA"]={"host":cfg["server.Teyvat Offline"].get("host","127.1"),"port":"8089","https":cfg["server.Teyvat Offline"].get("https","false")}
    for d in ("config/gclauncher","data","cache","state"): (lc/d).mkdir(parents=True,exist_ok=True,mode=0o700)
    with (lc/"config/gclauncher/config.ini").open("w") as f:new.write(f)
    # Fresh Wine prefix; never copy prior login state or private browser/registry data.
    (lc/"data/prefix").mkdir(mode=0o700)
    (lc/"data/umu").mkdir(mode=0o700)
    (lc/"data/umu/steamrt4").symlink_to((r/"launcher/isolated-data/umu/steamrt4").resolve(),target_is_directory=True)
    shim=r/"launcher/isolated-data/umu/umu-shim"
    if shim.is_file():shutil.copy2(shim,lc/"data/umu/umu-shim")
    secret=target/"account-password"
    fd=os.open(secret,os.O_WRONLY|os.O_CREAT|os.O_EXCL,0o600)
    with os.fdopen(fd,"w") as f:f.write(secrets.token_hex(8)+"\n")
    manifest={"schema":"teyvat-human-qa-v1","server_commit":a.commit,"overlay_sha256":sha(target/"qa-overlay.jar"),"base_sha256":sha(base),"playtest_overlay_sha256":sha(play),"http_port":8089,"game_port":22102,"mongo_port":27113,"collection":"teyvat_human_story_qa","qa_uid":701,"account":"storyqa","speed":"1x","client_version":"7.3.0"}
    (target/"manifest.json").write_text(json.dumps(manifest,indent=2)+"\n")
    print("Separate fresh QA profile prepared (server not started).")
if __name__=="__main__":main()
