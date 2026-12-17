import socket
import struct
import subprocess
import sys

HOST = "127.0.0.1"
PORT = 27183
MAX_PACKET = 16 * 1024 * 1024

def read_exact(sock, size):
    chunks = bytearray()
    while len(chunks) < size:
        part = sock.recv(size - len(chunks))
        if not part:
            return None
        chunks.extend(part)
    return bytes(chunks)

def main():
    print("USB Video Bridge receiver")
    print("Waiting for Android stream at 127.0.0.1:27183 ...")
    print("Make sure: adb forward tcp:27183 tcp:27183")
    try:
        player = subprocess.Popen([
            "ffplay", "-window_title", "USB Video Bridge",
            "-fflags", "nobuffer", "-flags", "low_delay",
            "-f", "h264", "-i", "pipe:0"
        ], stdin=subprocess.PIPE)
    except FileNotFoundError:
        print("ERROR: ffplay was not found. Install FFmpeg and add its bin folder to PATH.")
        sys.exit(1)

    try:
        with socket.create_connection((HOST, PORT), timeout=30) as sock:
            sock.settimeout(None)
            print("Connected. Start screen capture on your phone and approve the prompt.")
            while True:
                header = read_exact(sock, 4)
                if header is None:
                    break
                (length,) = struct.unpack(">I", header)
                if length <= 0 or length > MAX_PACKET:
                    raise ValueError(f"Invalid H.264 packet length: {length}")
                payload = read_exact(sock, length)
                if payload is None:
                    break
                player.stdin.write(payload)
                player.stdin.flush()
    except ConnectionRefusedError:
        print("Connection refused. Start screen capture on the phone first, then run this receiver again.")
    except (BrokenPipeError, OSError) as exc:
        print(f"Stream ended: {exc}")
    finally:
        if player.stdin:
            try:
                player.stdin.close()
            except OSError:
                pass
        try:
            player.terminate()
            player.wait(timeout=3)
        except Exception:
            player.kill()

if __name__ == "__main__":
    main()
