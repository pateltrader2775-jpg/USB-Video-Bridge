import os
import socket, struct, subprocess, sys, time, threading
from pathlib import Path
HOST, VIDEO_PORT, GAME_PORT, MIC_PORT = "127.0.0.1", 27183, 27184, 27185
MAX_PACKET = 16 * 1024 * 1024

def app_dir():
    return Path(sys.executable).resolve().parent if getattr(sys, "frozen", False) else Path(__file__).resolve().parent

def tool(name):
    root=app_dir(); names=[name,name+".exe"] if os.name=="nt" and not name.lower().endswith(".exe") else [name]
    for folder in [root,root/"platform-tools",root/"ffmpeg"/"bin"]:
        for n in names:
            p=folder/n
            if p.is_file(): return str(p)
    return name

def setup_adb():
    try: r=subprocess.run([tool("adb"),"devices"],capture_output=True,text=True,timeout=15)
    except (OSError,subprocess.TimeoutExpired) as e: print("ADB error:",e); return False
    print(r.stdout.strip()); devices=[x.split() for x in r.stdout.splitlines()[1:] if x.strip()]
    if r.returncode or not any(len(x)>1 and x[1]=="device" for x in devices):
        print("No authorized phone. Enable USB debugging and approve this PC."); return False
    for port in [VIDEO_PORT,GAME_PORT,MIC_PORT]:
        f=subprocess.run([tool("adb"),"forward",f"tcp:{port}",f"tcp:{port}"],capture_output=True,text=True)
        if f.returncode: print(f.stderr); return False
    return True

def exact(sock,n):
    b=bytearray()
    while len(b)<n:
        x=sock.recv(n-len(b))
        if not x: return None
        b.extend(x)
    return bytes(b)

def audio_worker(port, channels, label, stop):
    player=None
    try:
        player=subprocess.Popen([tool("ffplay"),"-nodisp","-autoexit","-loglevel","error","-f","s16le","-ar","48000","-ac",str(channels),"-i","pipe:0"],stdin=subprocess.PIPE)
        print(label+" audio output started; route Windows playback to OBS Desktop Audio.")
        while not stop.is_set():
            try:
                with socket.create_connection((HOST,port),timeout=4) as sock:
                    sock.settimeout(None)
                    while not stop.is_set():
                        data=sock.recv(8192)
                        if not data: break
                        if player.poll() is not None: return
                        player.stdin.write(data); player.stdin.flush()
            except (ConnectionRefusedError,TimeoutError): time.sleep(1)
    except Exception as e: print(label+" audio unavailable:",e)
    finally:
        if player:
            try: player.stdin.close(); player.terminate(); player.wait(timeout=2)
            except Exception:
                try: player.kill()
                except Exception: pass

def main():
    print("USB Video Bridge - Windows video + PCM audio receiver")
    if not setup_adb(): input("Fix USB/ADB and press Enter."); return 2
    stop=threading.Event()
    threads=[
        threading.Thread(target=audio_worker,args=(GAME_PORT,2,"Game",stop),daemon=True),
        threading.Thread(target=audio_worker,args=(MIC_PORT,1,"Microphone",stop),daemon=True)
    ]
    for t in threads: t.start()
    try:
        player=subprocess.Popen([tool("ffplay"),"-window_title","USB Video Bridge","-fflags","nobuffer","-flags","low_delay","-f","h264","-i","pipe:0"],stdin=subprocess.PIPE)
    except OSError as e:
        stop.set(); print("FFplay launch failed:",e); input("Press Enter."); return 3
    try:
        print("Waiting for phone. Start capture in Android app; approve screen and audio prompts.")
        print("OBS: capture the video window and Windows Desktop Audio. Audio capture is subject to Android/game restrictions.")
        while True:
            try:
                with socket.create_connection((HOST,VIDEO_PORT),timeout=5) as s:
                    s.settimeout(None); print("Phone video connected.")
                    while True:
                        h=exact(s,4)
                        if h is None: break
                        size,=struct.unpack(">I",h)
                        if not 0<size<=MAX_PACKET: raise ValueError("Invalid H.264 packet size")
                        data=exact(s,size)
                        if data is None: break
                        if player.poll() is not None: return 4
                        player.stdin.write(data); player.stdin.flush()
                print("Video disconnected; reconnecting..."); time.sleep(1)
            except (ConnectionRefusedError,TimeoutError): time.sleep(1)
    except KeyboardInterrupt: print("Stopping.")
    except (OSError,ValueError,BrokenPipeError) as e: print("Receiver stopped:",e); return 5
    finally:
        stop.set()
        try: player.stdin.close(); player.terminate(); player.wait(timeout=3)
        except Exception:
            try: player.kill()
            except Exception: pass
    return 0

if __name__=="__main__": raise SystemExit(main())
