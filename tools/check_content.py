#!/usr/bin/env python3
"""Content gate: the APK must carry real, sourced content — no placeholders.

Fails the build when the bundled assets are missing, truncated, or still carry
sample numbers/text. Every check is on the bytes that go inside the APK.
"""
import gzip, json, os, re, sys

ROOT = sys.argv[1] if len(sys.argv) > 1 else '.'
A = os.path.join(ROOT, 'app/src/main/assets/content')
problems = []


def load(name):
    p = os.path.join(A, name)
    if not os.path.isfile(p):
        problems.append('missing ' + name)
        return None
    try:
        return json.load(open(p, encoding='utf-8'))
    except Exception as e:
        problems.append('%s unreadable: %s' % (name, e))
        return None


quran = os.path.join(A, 'quran.txt.gz')
if not os.path.isfile(quran):
    problems.append('missing quran.txt.gz')
    ayat = 0
else:
    text = gzip.open(quran, 'rt', encoding='utf-8').read()
    lines = [l for l in text.split('\n') if l.strip()]
    ayat = len(lines)
    if ayat != 6236:
        problems.append('quran has %d ayat, expected 6236' % ayat)
    if not lines[0].startswith('1|1|') or len(lines[0]) < 20:
        problems.append('first line does not look like the uthmani corpus')

rules = load('rules.json')
chapters = load('chapters.json')
credits = load('credits.json')
meta = load('meta.json')
audio_index = load('audio/index.json')

if rules:
    rs = rules.get('rules') or []
    if len(rs) < 18:
        problems.append('rules.json has %d rules' % len(rs))
    for r in rs:
        for k in ('id', 'label', 'definition', 'positions', 'ayat', 'sources'):
            if k not in r:
                problems.append('rule %s missing %s' % (r.get('id'), k))
        srcs = r.get('sources') or []
        if not srcs:
            problems.append('rule %s has no sources' % r.get('id'))
        if not r.get('evidence'):
            problems.append('rule %s has no verification note' % r.get('id'))

curriculum = load('curriculum.json')
lesson_rules = load('lesson_rules.json')
pos_ids = set()
pos_path = os.path.join(A, 'positions.json.gz')
if not os.path.isfile(pos_path):
    problems.append('missing positions.json.gz')
else:
    try:
        idx = json.load(gzip.open(pos_path, 'rt', encoding='utf-8'))
        for rows in idx.values():
            for e in rows:
                if e:
                    pos_ids.add(e[0])
    except Exception as e:
        problems.append('positions.json.gz unreadable: %s' % e)

if lesson_rules and curriculum:
    lr_map = lesson_rules.get('lessonRules') or {}
    lesson_ids = [l['id'] for st in curriculum.get('stages') or []
                  for l in st.get('lessons') or []]
    extra = [k for k in lr_map if k not in lesson_ids]
    if extra:
        problems.append('lesson_rules rows for lessons not in the curriculum: %s' % sorted(extra))
    missing_rows = [i for i in lesson_ids if i not in lr_map]
    if missing_rows:
        problems.append('lessons with no lesson_rules row: %s' % missing_rows)
    for lid, rids in lr_map.items():
        if len(set(rids)) != len(rids):
            problems.append('lesson %s repeats a rule id' % lid)
        for rid in rids:
            if pos_ids and rid not in pos_ids:
                problems.append('lesson %s points at unknown rule %s' % (lid, rid))

if chapters and rules:
    ids = {r['id'] for r in rules['rules']}
    seen = set()
    for ch in chapters['chapters']:
        for rid in ch['ruleIds']:
            if rid not in ids:
                problems.append('chapter %s points at unknown rule %s' % (ch['id'], rid))
            seen.add(rid)
    missing = ids - seen
    if missing:
        problems.append('rules not reachable from any chapter: %s' % sorted(missing))

if audio_index:
    recs = audio_index.get('reciters') or []
    if len(recs) < 5:
        problems.append('audio index has %d reciters' % len(recs))
    if any(r['id'] == 'husary_muallim' for r in recs):
        problems.append('husary_muallim must not ship (unverified rights)')
    urls_path = os.path.join(A, 'audio/urls.json')
    if not os.path.isfile(urls_path):
        problems.append('missing audio/urls.json')
    else:
        urls = json.load(open(urls_path, encoding='utf-8'))
        for r in recs:
            rows = urls.get(r['id']) or []
            if len(rows) != 114:
                problems.append('%s has %d surah rows' % (r['id'], len(rows)))
            for row in rows:
                if not str(row[0]).startswith('https://') or not row[0].endswith('.mp3'):
                    problems.append('%s has a bad audio url' % r['id'])
                    break

if credits:
    if 'mp3quran' not in json.dumps(credits.get('audioRights') or {}, ensure_ascii=False):
        problems.append('credits.json is missing the mp3quran rights basis')
    if not (credits.get('audio') or []):
        problems.append('credits.json has no audio attribution')
    for r in credits.get('audio') or []:
        if not r.get('attribution'):
            problems.append('reciter %s has no attribution text' % r.get('id'))

if meta:
    if len(meta.get('surahs') or []) != 114:
        problems.append('meta.json has %d surahs' % len(meta.get('surahs') or []))

# placeholder sweep over everything the app can draw text from
BAD = [r'\bTODO\b', r'\bLorem\b', r'نص توضيحي', r'بيانات تجريبية', r'مثال توضيحي', r'\bXXX\b']
for dirpath, _, names in os.walk(A):
    for n in names:
        if not n.endswith('.json'):
            continue
        p = os.path.join(dirpath, n)
        try:
            body = open(p, encoding='utf-8').read()
        except Exception:
            continue
        for pat in BAD:
            if re.search(pat, body):
                problems.append('placeholder %r in %s' % (pat, os.path.relpath(p, A)))

if problems:
    print('CONTENT GATE FAILED')
    for p in problems:
        print(' -', p)
    sys.exit(1)
print('content gate ok: %d ayat, %d rules, %d chapters, %d reciters'
      % (ayat, len(rules['rules']), len(chapters['chapters']), len(audio_index['reciters'])))
