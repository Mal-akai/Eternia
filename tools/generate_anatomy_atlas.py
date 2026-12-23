"""Compatibility entry point for the Codex anatomy exporter."""
import subprocess
from pathlib import Path

if __name__ == "__main__":
    subprocess.run(["node", "tools/anatomy/export.cjs"], cwd=Path(__file__).resolve().parents[1], check=True)
