#!/usr/bin/env python3
"""Reads javac output and rewrites `recv.m(args)` to `E.m(recv, args)` where m is a 1.20 entity accessor that
port.E provides and javac says recv's type lacks it. Usage: efix_1122.py <javac-output> <src-root>"""
import re, sys, os, collections

src = open(os.path.join(os.path.dirname(__file__), '..', 'src/main/java/com/bromax/exofall/port/E.java')).read()
METHODS = set(re.findall(r'public static [\w<>?,. \[\]]+ (\w+)\(', src))

out = open(sys.argv[1]).read().split('\n')
edits = collections.defaultdict(list)
i = 0
while i < len(out):
    m = re.match(r'(/.*\.java):(\d+): error: cannot find symbol', out[i])
    if m and i + 3 < len(out):
        caret = out[i + 2].index('^') if '^' in out[i + 2] else -1
        sym = re.search(r'symbol:\s+method (\w+)\(', out[i + 3])
        if sym and sym.group(1) in METHODS and caret >= 0:
            edits[(m.group(1), int(m.group(2)))].append((caret, sym.group(1), out[i + 1]))
        elif caret >= 0 and re.search(r'symbol:\s+method (multiply|horizontalDistance|horizontalDistanceSqr)\(', out[i + 3]):
            vm = re.search(r'method (\w+)\(', out[i + 3]).group(1)
            edits[(m.group(1), int(m.group(2)))].append((caret, 'V:' + vm, out[i + 1]))
    a = re.match(r'(/.*\.java):(\d+): error: method (\w+) in class (\w+) cannot be applied', out[i])
    if a and i + 2 < len(out) and '^' in out[i + 2]:
        caret = out[i + 2].index('^')
        key = (a.group(4), a.group(3))
        if key == ('Vec3d', 'add'):
            edits[(a.group(1), int(a.group(2)))].append((caret, 'R:add:addVector', out[i + 1]))
        elif a.group(3) in METHODS:
            edits[(a.group(1), int(a.group(2)))].append((caret, a.group(3), out[i + 1]))
    i += 1

STOP = set(' \t(,!=+-*/<>?:;{}&|')


def receiver_start(line, dot):
    depth = 0
    k = dot
    while k > 0:
        c = line[k - 1]
        if c == ')':
            depth += 1
        elif c == '(':
            if depth == 0:
                break
            depth -= 1
        elif depth == 0 and c in STOP:
            break
        k -= 1
    return k


n = 0
for (path, ln), items in edits.items():
    lines = open(path).read().split('\n')
    line = lines[ln - 1]
    for caret, name, shown in sorted(set(items), reverse=True):
        if name.startswith('R:'):
            _, old, new = name.split(':')
            j = line.find('.' + old + '(', max(0, caret - 1))
            if j >= 0:
                line = line[:j] + '.' + new + '(' + line[j + len(old) + 2:]
                n += 1
            continue
        cls = 'E'
        if name.startswith('V:'):
            cls, name = 'V', name[2:]
        # javac shows the line as is; find the '.name(' at or right after the caret
        j = line.find('.' + name + '(', max(0, caret - 1))
        if j < 0:
            continue
        a = receiver_start(line, j)
        recv = line[a:j]
        if not recv or recv in ('super', 'this', 'E', 'V'):
            continue
        after = j + len(name) + 2
        rest = line[after:]
        line = line[:a] + cls + '.' + name + '(' + recv + (')' + rest[1:] if rest.startswith(')') else ', ' + rest)
        n += 1
    lines[ln - 1] = line
    open(path, 'w').write('\n'.join(lines))
print(n, 'calls rewritten')
