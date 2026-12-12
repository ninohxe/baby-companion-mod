# Dev helper: dump Minecraft sources / signatures for classes listed in inspect/classes.txt
import os, re, subprocess, sys, zipfile, glob

roots = [os.path.expanduser('~/.gradle'), '.gradle']
jars = []
for r in roots:
    for dp, dn, fn in os.walk(r):
        for f in fn:
            if f.endswith('.jar') and ('minecraft' in f or 'fabric-rendering' in f or 'fabric-api' in f or 'fabric-screen' in f):
                jars.append(os.path.join(dp, f))
src_jars = [j for j in jars if 'sources' in os.path.basename(j)]
bin_jars = [j for j in jars if 'sources' not in os.path.basename(j)]
out = open('dump.txt', 'w')
out.write('SRC JARS:\n' + '\n'.join(src_jars) + '\nBIN JARS:\n' + '\n'.join(bin_jars) + '\n')
index = {}
for j in src_jars:
    with zipfile.ZipFile(j) as z:
        for n in z.namelist():
            if n.endswith('.java'):
                index.setdefault(n, j)
cp = ':'.join(bin_jars)
for line in open('inspect/classes.txt'):
    line = line.strip()
    if not line or line.startswith('#'):
        continue
    mode, name = line.split(' ', 1)
    if mode == 'find':
        out.write(f'=================== find {name}\n')
        for n in sorted(index):
            if re.search(name, n, re.I):
                out.write(n + '\n')
        continue
    if mode == 'jarfind':
        # jarfind <regex> : class files in the binary jars (e.g. Fabric API)
        out.write(f'=================== jarfind {name}\n')
        for j in bin_jars:
            try:
                with zipfile.ZipFile(j) as z:
                    for n in z.namelist():
                        if n.endswith('.class') and re.search(name, n):
                            out.write(n + '  [' + os.path.basename(j) + ']\n')
            except Exception:
                pass
        continue
    if mode == 'jpf':
        # javap on a fully qualified class name (also for Fabric API classes)
        out.write(f'=================== jpf {name}\n')
        r = subprocess.run(['javap', '-p', '-cp', cp, name], capture_output=True, text=True)
        out.write(r.stdout + r.stderr)
        continue
    if mode == 'grep':
        # grep <regex> : search all sources
        out.write(f'=================== grep {name}\n')
        cnt = 0
        for n, j in sorted(index.items()):
            with zipfile.ZipFile(j) as z:
                for i, l in enumerate(z.read(n).decode('utf-8', 'replace').splitlines()):
                    if re.search(name, l):
                        out.write(f'{n}:{i+1}: {l.strip()}\n'); cnt += 1
                        if cnt > 200: break
            if cnt > 200: break
        continue
    hits = [n for n in index if n.endswith('/' + name + '.java') or n == name.replace('.', '/') + '.java']
    if not hits:
        out.write(f'=================== {mode} {name} NOT FOUND\n')
    for n in hits:
        cls = n[:-5].replace('/', '.')
        out.write(f'=================== {mode} {cls}\n')
        if mode == 'src':
            with zipfile.ZipFile(index[n]) as z:
                out.write(z.read(n).decode('utf-8', 'replace') + '\n')
        else:
            r = subprocess.run(['javap', '-p', '-cp', cp, cls], capture_output=True, text=True)
            out.write(r.stdout + r.stderr)
out.close()
