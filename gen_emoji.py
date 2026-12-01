import urllib.request
import os.path
import re
import sys

EMOJIS_PATH = 'res/raw/emojis.txt'
EMOJI_TEST_PATH = 'emoji-test.txt'
EMOJI_TEST_URL = 'https://unicode.org/Public/emoji/latest/emoji-test.txt'

# Optional arguments make it possible to read a downloaded file from another
# directory: gen_emoji.py <emoji-test.txt> <emojis.txt>
INPUT_PATH = sys.argv[1] if len(sys.argv) > 1 else EMOJI_TEST_PATH
OUTPUT_PATH = sys.argv[2] if len(sys.argv) > 2 else EMOJIS_PATH


def rawEmojiFromCodes(codes):
    return ''.join([chr(int(c, 16)) for c in codes])


def getEmojiTestContents():
    if os.path.exists(INPUT_PATH):
        print(f'Using existing {INPUT_PATH}')
    else:
        print(f'Downloading {EMOJI_TEST_URL}')
        urllib.request.urlretrieve(EMOJI_TEST_URL, INPUT_PATH)
    return open(INPUT_PATH, mode='r', encoding='UTF-8').read()


# Newest emoji version whose glyphs the app assumes devices can render. The
# Unicode data is ahead of the emoji font shipped on many Android versions, and
# unsupported glyphs show up as blank cells in the emoji pane. Bump this only
# together with a device-support check.
MAX_VERSION = (17, 0)

# Data lines look like:
#   1F600 ; fully-qualified # 😀 E1.0 grinning face
# The name after the version token is what users can search for.
NAME_RE = re.compile(r'^\S+\s+E\d+\.\d+\s+(.*)$')
VERSION_RE = re.compile(r'E(\d+)\.(\d+)')


def emojiNameFromLine(line):
    if '#' not in line:
        return ''
    comment = line.split('#', 1)[1].strip()
    match = NAME_RE.match(comment)
    return match.group(1).strip() if match else ''


def emojiVersionFromLine(line):
    if '#' not in line:
        return None
    match = VERSION_RE.search(line.split('#', 1)[1])
    return (int(match.group(1)), int(match.group(2))) if match else None


emoji_list = []
group_indices = []
for line in getEmojiTestContents().splitlines():
    if line.startswith('# group:'):
        if len(group_indices) == 0 or len(emoji_list) > group_indices[-1]:
            group_indices.append(len(emoji_list))
    elif not line.startswith('#') and 'fully-qualified' in line:
        version = emojiVersionFromLine(line)
        if version is not None and version > MAX_VERSION:
            continue
        codes = line.split(';')[0].split()
        emoji_list.append((rawEmojiFromCodes(codes), emojiNameFromLine(line)))

with open(OUTPUT_PATH, 'w', encoding='UTF-8') as emojis:
    for emoji, name in emoji_list:
        emojis.write(f'{emoji}|{name}\n')
    emojis.write('\n')

    emojis.write(' '.join([str(g) for g in group_indices]))
    emojis.write('\n')

print(f'Parsed {len(emoji_list)} emojis in {len(group_indices)}')
