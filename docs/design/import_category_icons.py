"""Convert selected Apache-2.0 IconPark SVG paths to Android VectorDrawables.

Input: /tmp/gogether-iconpark.json from iconify/icon-sets/json/icon-park.json.
Local modifications: category palette and lighter strokes. No runtime dependency.
"""
import json
from pathlib import Path
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[2]
ICONS = json.loads(Path('/tmp/gogether-iconpark.json').read_text())['icons']
CHOICES = {
    'sports': ('badminton', '#F47847', '#A84A26', '#FFE4C0'),
    'study': ('bookshelf', '#6095DA', '#335B99', '#DDEBFF'),
    'social': ('peoples-two', '#B98ADD', '#78559F', '#F0E4FA'),
    'outdoor': ('tent', '#56AD8A', '#2D725A', '#D6F0DF'),
    'language': ('communication', '#E9AA45', '#9D702A', '#FFF0CB'),
    'photography': ('camera', '#7799B6', '#3D617D', '#D7EAF5'),
    'board_games': ('game-handle', '#D37B96', '#97485F', '#FBE0E8'),
    'reading': ('book-open', '#BD9269', '#855D40', '#F4E6D6'),
    'others': ('sun', '#EDB849', '#B37D21', '#FFF0B8'),
}

def geometry(e):
    a=e.attrib; tag=e.tag
    if tag=='path': return a['d']
    if tag=='circle':
        x,y,r=map(float,(a['cx'],a['cy'],a['r']))
        return f'M{x-r},{y}a{r},{r} 0 1,0 {2*r},0a{r},{r} 0 1,0 {-2*r},0'
    if tag=='rect':
        x,y,w,h=[float(a.get(k,0)) for k in ('x','y','width','height')]
        r=float(a.get('rx',0))
        return f'M{x+r},{y}H{x+w-r}Q{x+w},{y} {x+w},{y+r}V{y+h-r}Q{x+w},{y+h} {x+w-r},{y+h}H{x+r}Q{x},{y+h} {x},{y+h-r}V{y+r}Q{x},{y} {x+r},{y}Z'
    raise ValueError(tag)

for category,(name,main,outline,soft) in CHOICES.items():
    svg=ET.fromstring('<svg>'+ICONS[name]['body']+'</svg>')
    paths=[]
    palette={'#000':outline,'#2F88FF':main,'#43CCF8':soft,'#fff':'#FFFFFF','none':'#00000000'}
    if category=='others': palette['#fff']=main
    def visit(e, inherited):
        attrs={**inherited,**e.attrib}
        if e.tag in ('g','svg'):
            for child in e:visit(child,attrs)
            return
        values={'pathData':geometry(e),'fillColor':palette.get(attrs.get('fill','none'),attrs.get('fill','none'))}
        if attrs.get('stroke'):
            values.update(strokeColor=palette.get(attrs['stroke'],attrs['stroke']),strokeWidth='2.8',strokeLineCap=attrs.get('stroke-linecap','round'),strokeLineJoin=attrs.get('stroke-linejoin','round'))
        if attrs.get('fill-rule')=='evenodd':values['fillType']='evenOdd'
        paths.append('    <path '+' '.join(f'android:{k}="{v}"' for k,v in values.items())+' />')
    visit(svg,{})
    out='<!-- IconPark / ByteDance, Apache-2.0. Recolored; stroke adjusted for Gogether. -->\n'
    out+='<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="48dp" android:height="48dp" android:viewportWidth="48" android:viewportHeight="48">\n'+'\n'.join(paths)+'\n</vector>\n'
    (ROOT/'app/src/main/res/drawable'/f'category_{category}.xml').write_text(out)
print('Generated',len(CHOICES),'category vectors')
