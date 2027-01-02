# -*- coding: utf-8 -*-
# 轻量 Java 语法自检：检测行尾 // 吞掉代码、括号不配平（无需 JDK，纯文本扫描）
import re, sys, glob

def strip_literals(line):
    s = re.sub(r'"(\\.|[^"\\])*"', '""', line)
    s = re.sub(r"'(\\.|[^'\\])*'", "''", s)
    return s

def check(path):
    lines = open(path, encoding='utf-8').read().split('\n')
    errs = []
    depth = 0
    for i, raw in enumerate(lines):
        s = strip_literals(raw)
        # 1) 行尾 // 出现在括号/引号未闭合的表达式中 => 代码被注释吞掉
        idx = s.find('//')
        stripped = raw.strip()
        in_block_comment = stripped.startswith('*') or stripped.startswith('/*')
        if idx >= 0 and not in_block_comment:
            tail = s[idx+2:]
            head = s[:idx]
            if re.search(r'[({[]\s*$', head) or re.search(r'\b(if|for|while|else|return|case)\b.*[^(]\s*$', head):
                errs.append((i+1, '行尾//可能吞掉代码', raw.strip()[:100]))
            if re.search(r'[!&|=<>+\-*/?:.,]\s*$', head):
                errs.append((i+1, '行尾//紧跟在运算符后，疑似吞掉代码', raw.strip()[:100]))
        depth += s.count('{') - s.count('}')
        if depth < 0:
            errs.append((i+1, '花括号多出右括号', raw.strip()[:100]))
    if depth != 0:
        errs.append((0, '花括号不配平，差 %d 个 }' % depth, ''))
    return errs

bad = 0
for f in sorted(glob.glob('src/main/java/**/*.java', recursive=True)):
    e = check(f)
    if e:
        bad += 1
        print('::warning::%s 发现 %d 处疑点' % (f, len(e)))
        for ln, msg, txt in e:
            print('  L%s %s | %s' % (ln, msg, txt))
if bad == 0:
    print('Java 语法自检通过：无行尾注释吞码、括号全部配平')
else:
    print('::error::有 %d 个 Java 文件存在语法疑点，请先修复再构建' % bad)
    sys.exit(1)
