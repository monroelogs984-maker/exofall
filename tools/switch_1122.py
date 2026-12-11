#!/usr/bin/env python3
"""Rewrites Java 14 arrow switches into Java 8 switches, in place. Usage: switch_1122.py <file.java>..."""
import re, sys


def match_brace(s, i):
    """i points at '{'; returns index of the matching '}' (skips strings/chars)."""
    depth = 0
    j = i
    while j < len(s):
        c = s[j]
        if c in '"\'':
            q = c
            j += 1
            while s[j] != q:
                if s[j] == '\\':
                    j += 1
                j += 1
        elif c == '{':
            depth += 1
        elif c == '}':
            depth -= 1
            if depth == 0:
                return j
        j += 1
    raise ValueError('unbalanced')


def split_cases(body):
    """Top-level 'case X ->' / 'default ->' arms: list of (labels, code, is_block)."""
    arms = []
    i = 0
    pat = re.compile(r'\s*(case\s+([^:\n]+?)|default)\s*->\s*')
    while True:
        m = pat.match(body, i)
        if not m:
            break
        labels = None if m.group(1) == 'default' else [x.strip() for x in m.group(2).split(',')]
        j = m.end()
        if body[j] == '{':
            k = match_brace(body, j)
            arms.append((labels, body[j:k + 1], True))
            i = k + 1
        else:
            # expression up to the ';' at depth 0
            depth = 0
            k = j
            while True:
                c = body[k]
                if c in '([{':
                    depth += 1
                elif c in ')]}':
                    depth -= 1
                elif c in '"\'':
                    q = c
                    k += 1
                    while body[k] != q:
                        if body[k] == '\\':
                            k += 1
                        k += 1
                elif c == ';' and depth == 0:
                    break
                k += 1
            arms.append((labels, body[j:k].strip(), False))
            i = k + 1
    rest = body[i:].strip()
    if rest:
        raise ValueError('unparsed switch tail: ' + rest[:60])
    return arms


def label(labels):
    return 'default:' if labels is None else ' '.join(f'case {l}:' for l in labels)


def convert_one(s):
    for m in re.finditer(r'switch\s*\(', s):
        # find the '{' after the selector
        p = m.end() - 1
        depth = 0
        k = p
        while True:
            if s[k] == '(':
                depth += 1
            elif s[k] == ')':
                depth -= 1
                if depth == 0:
                    break
            k += 1
        sel = s[p:k + 1]
        b = s.index('{', k)
        e = match_brace(s, b)
        body = s[b + 1:e]
        if not re.match(r'\s*(case\s+[^:\n]+?|default)\s*->', body):
            continue
        arms = split_cases(body)
        line_start = s.rfind('\n', 0, m.start()) + 1
        indent = re.match(r'\s*', s[line_start:]).group(0)
        before = s[line_start:m.start()]
        has_default = any(a[0] is None for a in arms)
        ind2 = indent + '    '
        if re.search(r'\breturn\s*$', before):
            out = [f'switch {sel} {{']
            for labels, code, blk in arms:
                out.append(f'{ind2}{label(labels)} ' + (code if blk else f'return {code};'))
            if not has_default:
                out.append(f'{ind2}default: throw new IllegalStateException();')
            out.append(f'{indent}}}')
            new = '\n'.join(out)
            start = line_start + before.rfind('return')
            end = e + 1
            if s[end] == ';':
                end += 1
            return s[:start] + new + s[end:], True
        if re.search(r'->\s*$', before):
            # lambda whose body is a switch expression
            out = ['{ switch ' + sel + ' {']
            for labels, code, blk in arms:
                out.append(f'{ind2}{label(labels)} ' + (code if blk else f'return {code};'))
            if not has_default:
                out.append(f'{ind2}default: throw new IllegalStateException();')
            out.append(f'{indent}}} }}')
            return s[:m.start()] + '\n'.join(out) + s[e + 1:], True
        am = re.search(r'(?:(?:final\s+)?([\w.<>\[\]]+)\s+)?(\w+)\s*=\s*$', before)
        if am:
            typ, var = am.group(1), am.group(2)
            out = [f'{typ} {var};' if typ else '', f'{indent}switch {sel} {{']
            for labels, code, blk in arms:
                if blk:
                    code = re.sub(r'\byield\s+([^;]+);', rf'{var} = \1; break;', code)
                    out.append(f'{ind2}{label(labels)} {code}')
                else:
                    out.append(f'{ind2}{label(labels)} {var} = {code}; break;')
            if not has_default:
                out.append(f'{ind2}default: throw new IllegalStateException();')
            out.append(f'{indent}}}')
            new = '\n'.join(x for x in out if x)
            start = line_start + am.start()
            end = e + 1
            if s[end] == ';':
                end += 1
            return s[:start] + new + s[end:], True
        if before.strip() == '':
            # statement switch: arms don't fall through
            out = [f'switch {sel} {{']
            for labels, code, blk in arms:
                out.append(f'{ind2}{label(labels)} ' + ((code if re.search(r"(return|throw)[^;]*;\s*\}$", code) else f'{code} break;') if blk else f'{code}; break;'))
            out.append(f'{indent}}}')
            return s[:m.start()] + '\n'.join(out) + s[e + 1:], True
        print('  unhandled switch context:', before.strip()[-60:], file=sys.stderr)
    return s, False


for path in sys.argv[1:]:
    with open(path) as f:
        s = f.read()
    n = 0
    while True:
        try:
            s, changed = convert_one(s)
        except ValueError as ex:
            print('  ' + path.split('/')[-1] + ':', ex, file=sys.stderr)
            break
        if not changed:
            break
        n += 1
    with open(path, 'w') as f:
        f.write(s)
    print(path.split('/')[-1], n, 'switches')
