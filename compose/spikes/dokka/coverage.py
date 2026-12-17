"""KDoc coverage per module from a Dokka run (docs ticket 0530's spike).

Usage: python3 coverage.py <gradle log of :dokkaGenerate with reportUndocumented> <build/dokka/html/scripts/pages.json>

Declarations are the search index's entries (pages.json) less constructors, which Dokka's
reportUndocumented never reports; undocumented ones are its "Undocumented:" warnings.
"""
import json,collections,re,sys
log,pages=sys.argv[1],sys.argv[2]
p=json.load(open(pages))
tot=collections.Counter(); ovr=collections.Counter()
for e in p:
    m=e['location'].split('/')[0]
    if e['name'].startswith('constructor('): continue
    tot[m]+=1
    if 'override ' in e['name']: ovr[m]+=1
und=collections.Counter(); kinds=collections.defaultdict(collections.Counter); und_ovr=collections.Counter()
OV={'toString','equals','hashCode','close','compareTo'}
for line in open(log):
    mm=re.match(r'w: \[:([^:]+):dokka\w+\] Undocumented: (.*) \((\w+)\)$',line.strip())
    if not mm: continue
    m,dri=mm.group(1),mm.group(2)
    und[m]+=1
    parts=dri.split('/')
    idx=next((i for i,x in enumerate(parts) if '#' in x),None)
    if idx is None: k='class'; call=''
    elif idx==2: k='top-level'; call=parts[1]
    else: k='member'; call=parts[idx-1]
    if call in OV: und_ovr[m]+=1
    kinds[m][k]+=1
print('| Module | Declarations | Undocumented | Covered | Undoc classes | Undoc top-level | Undoc members | of which toString/equals/hashCode/close |')
T=U=0
for m in sorted(tot):
    t,u=tot[m],und[m]
    T+=t;U+=u
    print(f"| {m} | {t} | {u} | {100*(t-u)/t:.0f}% | {kinds[m]['class']} | {kinds[m]['top-level']} | {kinds[m]['member']} | {und_ovr[m]} |")
print('total',T,U,f"{100*(T-U)/T:.1f}%")
ti=sum(v for k,v in tot.items() if 'icons' not in k); ui=sum(v for k,v in und.items() if 'icons' not in k)
print('excl icons',ti,ui,f"{100*(ti-ui)/ti:.1f}%")
print('overrides in pages',dict(ovr))
