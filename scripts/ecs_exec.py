from __future__ import annotations

import argparse
import sys
from pathlib import Path

import paramiko


def load_credentials(path: Path) -> tuple[str, str, str]:
    values: dict[str, str] = {}
    for line in path.read_text(encoding="utf-8-sig").splitlines():
        if "=" in line:
            key, value = line.split("=", 1)
        elif ":" in line:
            key, value = line.split(":", 1)
        elif "：" in line:
            key, value = line.split("：", 1)
        else:
            continue
        values[key.strip().lower()] = value.strip()
    try:
        return values["ip"], values["账号"], values["密码"]
    except KeyError as exc:
        raise SystemExit(f"missing credential field: {exc.args[0]}") from None


def main() -> int:
    parser = argparse.ArgumentParser(description="Execute one command on the configured ECS over SSH.")
    parser.add_argument("--credentials", type=Path, default=Path(r"E:\Projects\Server\账号密码.txt"))
    parser.add_argument("--timeout", type=int, default=300)
    parser.add_argument("--stdin", action="store_true", help="execute script text read from stdin")
    parser.add_argument(
        "--put", nargs=2, metavar=("LOCAL", "REMOTE"), help="upload one local file over SFTP"
    )
    parser.add_argument("command", nargs="*")
    args = parser.parse_args()
    command = "" if args.put else (sys.stdin.read() if args.stdin else " ".join(args.command))
    if not args.put and not command.strip():
        parser.error("a command, --stdin script, or --put is required")
    host, username, password = load_credentials(args.credentials)
    client = paramiko.SSHClient()
    known_hosts = Path.home() / ".ssh" / "known_hosts"
    if known_hosts.exists():
        client.load_host_keys(str(known_hosts))
    client.set_missing_host_key_policy(paramiko.AutoAddPolicy())
    try:
        client.connect(
            hostname=host,
            username=username,
            password=password,
            timeout=15,
            banner_timeout=15,
            auth_timeout=15,
            look_for_keys=False,
            allow_agent=False,
        )
        if args.put:
            sftp = client.open_sftp()
            try:
                sftp.put(args.put[0], args.put[1])
            finally:
                sftp.close()
            return 0
        _, stdout, stderr = client.exec_command(command, timeout=args.timeout, get_pty=False)
        for line in stdout:
            sys.stdout.write(line)
        error = stderr.read().decode("utf-8", errors="replace")
        if error:
            sys.stderr.write(error)
        return stdout.channel.recv_exit_status()
    finally:
        client.close()


if __name__ == "__main__":
    raise SystemExit(main())
