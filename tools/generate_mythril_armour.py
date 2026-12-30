# Original entry point now generates the layered 3D Mythril armour.
from pathlib import Path
import runpy
runpy.run_path(str(Path(__file__).with_name('generate_mythril_3d.py')),run_name='__main__')
