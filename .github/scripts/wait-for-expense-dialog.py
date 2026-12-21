import os
import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path


remote_xml = "/sdcard/expense-tracker-window.xml"
local_xml = Path(os.environ["RUNNER_TEMP"]) / "expense-tracker-window.xml"

for attempt in range(30):
    subprocess.run(
        ["adb", "shell", "uiautomator", "dump", remote_xml],
        check=True,
        stdout=subprocess.DEVNULL,
    )
    subprocess.run(
        ["adb", "pull", remote_xml, str(local_xml)],
        check=True,
        stdout=subprocess.DEVNULL,
    )

    root = ET.parse(local_xml).getroot()
    visible = {
        value
        for node in root.iter("node")
        for value in (
            node.attrib.get("text", ""),
            node.attrib.get("content-desc", ""),
            node.attrib.get("hint", ""),
        )
        if value
    }
    if "Add expense" in visible:
        break
    time.sleep(1)
