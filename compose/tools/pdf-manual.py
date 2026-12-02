# Writes the "manual" PDF that samples/pdf shows beside its invoice and the PdfView tests read:
#   python3 tools/pdf-manual.py
# It writes ManualPdf.kt into samples/pdf and into compose-raven-foundation's tests (the same bytes).
#
# Five pages of 400 x 500 points: a cover and a contents page labelled i and ii, then chapters
# numbered 1 to 3 (PageLabels); the contents page links to each chapter (internal links), the
# third chapter links to a web page; an outline of three chapters, the first with a section;
# and the information: title, author, subject, keywords, creator, producer and both dates.
import base64, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
WEB = 'https://example.com/raven/manual'

pages = [
    ('Raven Manual', ['A short guide to the viewer']),
    ('Contents', ['1  Getting started', '2  Reading a document', '3  Going further']),
    ('1  Getting started', ['Open a document with Open...', 'Installing', 'Copy the files somewhere.']),
    ('2  Reading a document', ['Scroll, zoom and fit the pages.', 'Find words with the field.']),
    ('3  Going further', ['More on the web site.']),
]

def page_stream(title, lines):
    out = ['BT /F1 22 Tf 40 440 Td (%s) Tj ET' % title]
    y = 400
    for line in lines:
        out.append('BT /F1 13 Tf 40 %d Td (%s) Tj ET' % (y, line))
        y -= 30
    return '\n'.join(out).encode()

objects = {}
n_pages = len(pages)
page_obj = lambda i: 3 + 2 * i                 # each page, its stream after it
font = 3 + 2 * n_pages
info = font + 1
outlines = info + 1
annots_start = outlines + 1

# links: contents page (index 1) to chapters 2, 3, 4 at their tops; chapter 3 (index 4) to the web
links = []
for k, target in enumerate([2, 3, 4]):
    y = 400 - 30 * k
    links.append((1, '[%d %d %d %d]' % (36, y - 6, 320, y + 16), '/Dest [%d 0 R /XYZ 0 500 0]' % page_obj(target)))
links.append((4, '[36 394 320 416]', '/A << /S /URI /URI (%s) >>' % WEB))
annot_of = {}
for k, (on, rect, action) in enumerate(links):
    n = annots_start + k
    objects[n] = ('<< /Type /Annot /Subtype /Link /Rect %s /Border [0 0 0] %s >>' % (rect, action)).encode()
    annot_of.setdefault(on, []).append(n)
bookmarks = annots_start + len(links)
# outline: Getting started (> Installing), Reading a document, Going further
b_start, b_install, b_read, b_further = bookmarks, bookmarks + 1, bookmarks + 2, bookmarks + 3
objects[outlines] = ('<< /Type /Outlines /First %d 0 R /Last %d 0 R /Count 3 >>' % (b_start, b_further)).encode()
objects[b_start] = ('<< /Title (Getting started) /Parent %d 0 R /Next %d 0 R /First %d 0 R /Last %d 0 R /Count 1 /Dest [%d 0 R /XYZ 0 500 0] >>'
                    % (outlines, b_read, b_install, b_install, page_obj(2))).encode()
objects[b_install] = ('<< /Title (Installing) /Parent %d 0 R /Dest [%d 0 R /XYZ 0 350 0] >>' % (b_start, page_obj(2))).encode()
objects[b_read] = ('<< /Title (Reading a document) /Parent %d 0 R /Prev %d 0 R /Next %d 0 R /Dest [%d 0 R /XYZ 0 500 0] >>'
                   % (outlines, b_start, b_further, page_obj(3))).encode()
objects[b_further] = ('<< /Title (Going further) /Parent %d 0 R /Prev %d 0 R /Dest [%d 0 R /XYZ 0 500 0] >>'
                      % (outlines, b_read, page_obj(4))).encode()
count = b_further

kids = ' '.join('%d 0 R' % page_obj(i) for i in range(n_pages))
objects[1] = ('<< /Type /Catalog /Pages 2 0 R /Outlines %d 0 R /PageMode /UseOutlines '
              '/PageLabels << /Nums [0 << /S /r >> 2 << /S /D >>] >> >>' % outlines).encode()
objects[2] = ('<< /Type /Pages /Kids [%s] /Count %d >>' % (kids, n_pages)).encode()
for i, (title, lines) in enumerate(pages):
    n = page_obj(i)
    annots = ' /Annots [%s]' % ' '.join('%d 0 R' % a for a in annot_of[i]) if i in annot_of else ''
    objects[n] = ('<< /Type /Page /Parent 2 0 R /MediaBox [0 0 400 500] /Contents %d 0 R /Resources << /Font << /F1 %d 0 R >> >>%s >>'
                  % (n + 1, font, annots)).encode()
    stream = page_stream(title, lines)
    objects[n + 1] = b'<< /Length %d >>\nstream\n' % len(stream) + stream + b'\nendstream'
objects[font] = b'<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>'
objects[info] = (b"<< /Title (Raven Manual) /Author (The Raven authors) /Subject (Using the PDF viewer) "
                 b"/Keywords (pdf, viewer, manual) /Creator (pdf-manual.py) /Producer (compose-raven tools) "
                 b"/CreationDate (D:20261115093000+01'00') /ModDate (D:20261201120000Z) >>")

out = bytearray(b'%PDF-1.4\n'); offsets = {}
for n in range(1, count + 1):
    offsets[n] = len(out)
    out += b'%d 0 obj\n' % n + objects[n] + b'\nendobj\n'
xref = len(out)
out += b'xref\n0 %d\n0000000000 65535 f \n' % (count + 1)
for n in range(1, count + 1): out += b'%010d 00000 n \n' % offsets[n]
out += b'trailer\n<< /Size %d /Root 1 0 R /Info %d 0 R >>\nstartxref\n%d\n%%%%EOF\n' % (count + 1, info, xref)
data = bytes(out)

def kt(package, visibility):
    b64 = base64.b64encode(data).decode()
    chunks = [b64[i:i + 96] for i in range(0, len(b64), 96)]
    body = '\n'.join('    "%s" +' % c for c in chunks)[:-2]
    return ('@file:OptIn(ExperimentalEncodingApi::class)\n\npackage %s\n\nimport kotlin.io.encoding.Base64\n'
            'import kotlin.io.encoding.ExperimentalEncodingApi\n\n'
            '// Written by compose/tools/pdf-manual.py (do not edit; run it again).\n\n'
            '/** The manual: five pages (i, ii, then 1 to 3), an outline, links inside and to %s, and its information. */\n'
            '%sval ManualPdf: ByteArray = Base64.decode(\n%s,\n)\n' % (package, WEB, visibility, body))

targets = [
    (os.path.join(ROOT, 'samples/pdf/src/nativeMain/kotlin/raven/sample/pdf/ManualPdf.kt'), 'raven.sample.pdf', 'internal '),
    (os.path.join(ROOT, 'compose-raven-foundation/src/nativeTest/kotlin/raven/compose/foundation/ManualPdf.kt'), 'raven.compose.foundation', 'internal '),
]
for path, package, visibility in targets:
    open(path, 'w').write(kt(package, visibility))
print(len(data), 'bytes;', count, 'objects')
