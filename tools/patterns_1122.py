#!/usr/bin/env python3
"""Rewrites Java 16 pattern matching (`x instanceof T v`) for Java 8, in place: the binding is dropped and later
uses of v (to the end of the enclosing block) become ((T) (x)). Usage: patterns_1122.py <file.java>..."""
import re, sys

PAT = re.compile(r'\binstanceof\s+([\w.]+(?:<[^<>]*>)?)\s+([a-z]\w*)\b(?!\s*\()')
STOP = set('=;,{}?:!&|+-*/<>')


def expr_before(s, i):
    """Start index of the operand that ends just before index i (skipping spaces)."""
    j = i
    while j > 0 and s[j - 1].isspace():
        j -= 1
    depth = 0
    k = j
    while k > 0:
        c = s[k - 1]
        if c in ')]':
            depth += 1
        elif c in '([':
            if depth == 0:
                break
            depth -= 1
        elif depth == 0 and (c in STOP or c.isspace()):
            # allow "a . b" chains only without spaces; stop at keywords/operators
            if c.isspace():
                break
            break
        k -= 1
    return k, j


def block_end(s, i):
    """Index of the '}' closing the block that contains index i."""
    depth = 0
    k = i
    while k < len(s):
        c = s[k]
        if c == '"':
            k += 1
            while s[k] != '"':
                if s[k] == '\\':
                    k += 1
                k += 1
        elif c == '{':
            depth += 1
        elif c == '}':
            if depth == 0:
                return k
            depth -= 1
        k += 1
    return len(s)


def convert(s):
    matches = list(PAT.finditer(s))
    for m in reversed(matches):
        typ, var = m.group(1), m.group(2)
        a, b = expr_before(s, m.start())
        expr = s[a:b]
        if not expr:
            continue
        end = block_end(s, m.end())
        region = s[m.end():end]
        cast = '((' + re.sub(r'<.*>', '', typ) + ') (' + expr + '))'
        region = re.sub(r'(?<![\w.])' + re.escape(var) + r'\b(?!\s*->)', lambda _: cast, region)
        s = s[:m.start()] + 'instanceof ' + typ.split('<')[0] + s[m.end():m.end()] + region + s[end:]
    return s


for p in sys.argv[1:]:
    t = open(p).read()
    n = len(PAT.findall(t))
    if n:
        open(p, 'w').write(convert(t))
        print(p.split('/')[-1], n)
