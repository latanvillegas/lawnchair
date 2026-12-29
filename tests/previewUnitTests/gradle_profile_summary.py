"""Print local Gradle profile tables to CI logs without transmitting a build scan."""
from html.parser import HTMLParser
from pathlib import Path


class ProfileParser(HTMLParser):
    def __init__(self):
        super().__init__(convert_charrefs=True)
        self.rows = []
        self.row = None
        self.cell = None

    def handle_starttag(self, tag, attrs):
        if tag == "tr":
            self.row = []
        elif tag in ("th", "td") and self.row is not None:
            self.cell = []

    def handle_data(self, data):
        if self.cell is not None:
            self.cell.append(data)

    def handle_endtag(self, tag):
        if tag in ("th", "td") and self.cell is not None:
            self.row.append(" ".join("".join(self.cell).split()))
            self.cell = None
        elif tag == "tr" and self.row is not None:
            self.rows.append(self.row)
            self.row = None


def main():
    reports = sorted(Path("build/reports/profile").glob("profile-*.html"))
    if not reports:
        print("::warning::No local Gradle profile found (build may have failed early).")
        return
    parser = ProfileParser()
    try:
        parser.feed(reports[-1].read_text(encoding="utf-8"))
    except (OSError, UnicodeError) as exc:
        print(f"::warning::Unable to read local Gradle profile: {exc}")
        return
    if not parser.rows:
        print("::warning::No timing rows in the Gradle profile.")
        return
    print("Gradle local profile (parallel task durations are not additive):")
    for row in parser.rows:
        print(" | ".join(row))


if __name__ == "__main__":
    main()
