# German on the review page

How the page's language is chosen and where the German texts live.

## German

**The selected language.** The EN/DE switch is the reviewer's language,
and the tools tell the agent: every `notes` command and `review <id>`
starts with a line `REVIEWER'S LANGUAGE: German (de), selected on the
review page. ...`, a change is announced (`LANGUAGE CHANGED since your
last wait: ...`) and by itself ends a `--wait`, and each note, round and
approval says which language the page was in when it was sent. The agent
writes everything the reviewer reads in that language only, whatever
language the conversation or an older note is in.

The page's own texts are in English and German. The mob's texts are
English (everything committed is English); for a German-speaking
reviewer the agent writes `mobs/<id>/review/de.json` (never committed),
mapping the exact English text the page shows to German:

```json
{"Ambles, head low, stopping to sniff.": "Trottet mit gesenktem Kopf, bleibt zum Schnuppern stehen."}
```

Keys are a card value (name, real animal, habitat, an `[animations]`,
`[forms]` or `[coats]` line), a summary bullet without its `- `, a heading without
its `#`, a paragraph or list item of the full texts, an answer to a note,
a choice's question or label, or a question's header, text, option
label or option description. Without an entry the English shows.

Notes may be written in any language, whatever language the page shows.
For each note that is not in English the agent stores an English text
before it commits, with `python tools/assets.py notes <id> --english <n>
--text "..."`; the note keeps your words as `original` and the page keeps
showing them. For a written answer to a question (an **Other** text or a
text answer) the agent adds which answer it is: `notes <id> --english <n>
--answer <k> --text "..."`, where `<k>` is the question's number in the
note (1 to 4).
