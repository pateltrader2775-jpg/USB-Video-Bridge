import os
import socket, struct, subprocess, sys, time
from pathlib import Path
HOST, PORT, MAX_PACKET = "127.0.0.1", 27183, 16 * 1024 * 1024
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
    f=subprocess.run([tool("adb"),"forward",f"tcp:{PORT}",f"tcp:{PORT}"],capture_output=True,text=True)
    if f.returncode: print(f.stderr); return False
    return True
def exact(sock,n):
    b=bytearray()
    while len(b)<n:
        x=sock.recv(n-len(b))
        if not x: return None
        b.extend(x)
    return bytes(b)
def main():
    print("USB Video Bridge - Windows video receiver")
    if not setup_adb(): input("Fix USB/ADB and press Enter."); return 2
    try: player=subprocess.Popen([tool("ffplay"),"-window_title","USB Video Bridge","-fflags","nobuffer","-flags","low_delay","-f","h264","-i","pipe:0"],stdin=subprocess.PIPE)
    except OSError as e: print("FFplay launch failed:",e); input("Press Enter."); return 3
    try:
        print("Waiting for phone. Start screen capture in Android app.")
        while True:
            try:
                with socket.create_connection((HOST,PORT),timeout=5) as s:
                    s.settimeout(None); print("Phone connected.")
                    while True:
                        h=exact(s,4)
                        if h is None: break
                        size,=struct.unpack(">I",h)
                        if not 0<size<=MAX_PACKET: raise ValueError("Invalid H.264 packet size")
                        data=exact(s,size)
                        if data is None: break
                        if player.poll() is not None: return 4
                        player.stdin.write(data); player.stdin.flush()
                print("Stream disconnected; reconnecting..."); time.sleep(1)
            except (ConnectionRefusedError,TimeoutError): time.sleep(1)
    except KeyboardInterrupt: print("Stopping.")
    except (OSError,ValueError,BrokenPipeError) as e: print("Receiver stopped:",e); return 5
    finally:
        try: player.stdin.close(); player.terminate(); player.wait(timeout=3)
        except Exception:
            try: player.kill()
            except Exception: pass
    return 0
if __name__=="__main__": raise SystemExit(main())
