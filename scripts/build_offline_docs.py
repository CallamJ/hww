"""Build site/hww-docs.zip from this checkout without touching the online pages."""

import json
import os
import re
import shutil
import subprocess
import sys
from pathlib import Path
from tempfile import TemporaryDirectory

ROOT = Path(__file__).resolve().parents[1]
ARCHIVE = "hww-docs"


def local_search(site: Path) -> None:
    # Zensical's offline plugin emits search.js, but its worker shim comes from
    # a CDN. A blob URL lets file:// pages start the bundled worker locally.
    if not (site / "search.js").is_file():
        raise RuntimeError("Missing offline search index")
    (worker,) = (site / "assets/javascripts/workers").glob("search.*.js")
    source = json.dumps(worker.read_text(encoding="utf-8"))
    script = site / "offline-search.js"
    script.write_text(
        f"""{{
  const element = document.getElementById("__config");
  const config = JSON.parse(element.textContent);
  const source = {source};
  config.search = URL.createObjectURL(new Blob([source], {{type: "text/javascript"}}));
  element.textContent = JSON.stringify(config);
}}
""",
        encoding="utf-8",
    )

    for page in site.rglob("*.html"):
        html = page.read_text(encoding="utf-8")
        html, removed = re.subn(r'<script src="https://unpkg\.com/iframe-worker/shim"[^>]*></script>', "", html)
        # Update the theme configuration before its main script runs.
        src = Path(os.path.relpath(script, page.parent)).as_posix()
        html, inserted = re.subn(
            r'(<script id="__config"[^>]*>.*?</script>)',
            rf'\1<script src="{src}"></script>', html,
        )
        if removed != 1 or inserted != 1:
            raise RuntimeError(f"Check Zensical's offline search markup in {page}")
        page.write_text(html, encoding="utf-8")


def build(work: Path) -> None:
    # The README's pictures aren't used by the site, and its animation is half the size of the archive.
    shutil.copytree(ROOT / "docs", work / "docs", ignore=shutil.ignore_patterns("readme"))
    config = (ROOT / "zensical.toml").read_text(encoding="utf-8")
    # The repository badge requests live statistics from GitHub on every page.
    config = re.sub(r"^(repo_url|repo_name|site_url) = .*\n", "", config, flags=re.M)
    config += "\n[project.plugins.offline]\nenabled = true\n"
    (work / "zensical.toml").write_text(config, encoding="utf-8")
    subprocess.run([sys.executable, "-m", "zensical", "build", "--clean", "--strict"], cwd=work, check=True)

    site = work / "site"
    local_search(site)
    for notice in ("LICENSE", "LICENSE-FIRST", "NOTICE"):
        shutil.copyfile(ROOT / notice, site / notice)
    archive = Path(shutil.make_archive(str(work / ARCHIVE), "zip", site))
    output = ROOT / "site" / archive.name
    output.parent.mkdir(exist_ok=True)
    shutil.copyfile(archive, output)
    print(f"Created {output}")


if __name__ == "__main__":
    with TemporaryDirectory() as directory:
        build(Path(directory))
