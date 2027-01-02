import os
import re
import sys

JAVA_RE = r'(?:java|kotlin)(?:script)?$'


def strip_literals(line):
    out = []
    i = 0
    q = None
    esc = False
    while i < len(line):
        c = line[i]
        if esc:
            esc = False
            if q:
                out.append(' ')
            else:
                out.append(c)
            i += 1
            continue
        if c == '\\' and q:
            esc = True
            i += 1
            continue
        if q:
            if c == q:
                q = None
                out.append(' ')
            else:
                out.append(' ')
            i += 1
            continue
        if c in ('"', "'"):
            q = c
            out.append(' ')
            i += 1
            continue
        if c == '/' and i + 1 < len(line) and line[i + 1] == '/':
            break
        out.append(c)
        i += 1
    return ''.join(out)


def scan(path):
    problems = []
    depth = 0
    paren = 0
    with open(path, encoding='utf-8') as fh:
        for num, raw in enumerate(fh, 1):
            line = raw.rstrip('\n')
            code = strip_literals(line)
            comment_idx = None
            m = re.search(r'//.*$', line)
            codepart = line[:m.start()] if m else line
            if re.search(r'[;{}()\[\]=<>],?\s*$', codepart.rstrip()) is None and m and codepart.strip().endswith((';', '{', '}', ')', ']', 'else', 'do', 'try')):
                pass
            if m:
                tail = line[m.start():]
                if codepart.strip().endswith((';', '{', '}', ')', ']')):
                    problems.append((num, '行尾//可能吞掉代码', line.strip()))
            depth += code.count('{') - code.count('}')
            paren += code.count('(') - code.count(')')
            if depth < 0 or paren < 0:
                problems.append((num, '括号提前闭合', line.strip()))
    if depth != 0:
        problems.append((0, '花括号不配平, 净差 %d' % depth, ''))
    if paren != 0:
        problems.append((0, '圆括号不配平, 净差 %d' % paren, ''))
    return problems


def main():
    root = sys.argv[1] if len(sys.argv) > 1 else 'src/main/java'
    bad = 0
    for dirpath, _, names in os.walk(root):
        for name in sorted(names):
            if not re.search(JAVA_RE, name):
                continue
            full = os.path.join(dirpath, name)
            probs = scan(full)
            if probs:
                bad += 1
                print('::warning::%s 发现 %d 处疑点' % (full, len(probs)))
                for num, kind, txt in probs:
                    if num:
                        print('  L%d %s | %s' % (num, kind, txt[:90]))
                    else:
                        print('  %s' % kind)
    if bad:
        print('::error::有 %d 个 Java 文件存在语法疑点，请先修复再构建' % bad)
        return 1
    print('Java 语法自检通过：无行尾注释吞码、括号全部配平')
    return 0


if __name__ == '__main__':
    sys.exit(main())
