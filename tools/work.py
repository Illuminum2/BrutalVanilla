"""Read the live work queue and inspect claims without changing GitHub."""
import argparse
import json
import subprocess
import sys

REPO = "Illuminum2/BrutalVanilla"
QUEUE = 375


def fetch(path: str) -> list:
    try:
        result = subprocess.run(
            ["gh", "api", "--paginate", "--slurp", f"repos/{REPO}/{path}?per_page=100"],
            stdout=subprocess.PIPE, encoding="utf-8", check=True)
    except (FileNotFoundError, subprocess.CalledProcessError) as error:
        raise SystemExit("Cannot read GitHub. Check gh, login and network access.") from error
    pages = json.loads(result.stdout)
    if pages and isinstance(pages[0], dict):
        return pages
    return [item for page in pages for item in page]


def summary(issue: dict) -> str:
    labels = [label["name"] for label in issue["labels"]]
    owners = ["@" + user["login"] for user in issue["assignees"]]
    state = ", ".join([issue["state"], *labels, *owners])
    return f'#{issue["number"]} {issue["title"]} [{state}]'


def queue(items: list) -> str:
    shared, exclusive, other, pulls = [], [], [], []
    body = None
    for issue in items:
        labels = {label["name"] for label in issue["labels"]}
        if "pull_request" in issue:
            pulls.append(("Draft " if issue["draft"] else "") + summary(issue))
        elif issue["number"] == QUEUE:
            body = issue["body"]
        elif "collaboration" in labels:
            shared.append(summary(issue))
        elif "status: free" in labels and not issue["assignees"]:
            exclusive.append(summary(issue))
        else:
            other.append(summary(issue))

    lines = [f"Live queue #{QUEUE}", body or "Queue missing or closed. Check for a successor."]
    for heading, rows in [
        ("Exclusive candidates (verify before claiming)", exclusive),
        ("Collaboration (check individual parts and file overlap)", shared),
        ("Other issues (check follow-ups and dependencies)", other),
        ("Open PRs (check scope and files)", pulls),
    ]:
        lines.extend(["", heading, *rows])
    lines.append("\nPick one available task in the live queue. Check claims, branches and drafts first.")
    lines.append("Use python3 tools/work.py show NUMBER --full. Silence never releases a claim.")
    return "\n".join(lines)


def detail(issue: dict, comments: list, full: bool) -> str:
    lines = [summary(issue), issue["html_url"], issue["body"] or "", "",
             f"{len(comments)} comments, oldest first" + ("" if full else " (latest in full, use --full for earlier comments)")]
    for index, comment in enumerate(comments):
        body = comment["body"]
        if not full and index < len(comments) - 1:
            body = " ".join(body.split())
            if len(body) > 160:
                body = body[:160] + "…"
        lines.append(f'{comment["created_at"]} @{comment["user"]["login"]} {body}')
    return "\n".join(lines)


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(required=True, dest="command")
    commands.add_parser("next", help="show the queue, open issues and PRs")
    show = commands.add_parser("show", help="read an issue and its claim history")
    show.add_argument("number", type=int)
    show.add_argument("--full", action="store_true", help="print comments in full")
    args = parser.parse_args()
    sys.stdout.reconfigure(encoding="utf-8")    # Windows pipes default to the code page
    if args.command == "next":
        print(queue(fetch("issues")))
    else:
        path = f"issues/{args.number}"
        issue, = fetch(path)
        print(detail(issue, fetch(path + "/comments"), args.full))


if __name__ == "__main__":
    main()
