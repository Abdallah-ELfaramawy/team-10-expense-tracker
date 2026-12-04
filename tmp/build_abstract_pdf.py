import re, html
from pathlib import Path
from reportlab.lib import colors
from reportlab.lib.enums import TA_CENTER, TA_JUSTIFY, TA_LEFT
from reportlab.lib.pagesizes import letter
from reportlab.lib.styles import ParagraphStyle
from reportlab.platypus import BaseDocTemplate, PageTemplate, Frame, Paragraph, Spacer, Table, TableStyle, ListFlowable, ListItem, NextPageTemplate, KeepTogether, PageBreak, FrameBreak

source=Path('docs/abstract.tex').read_text(encoding='utf-8')
def inline(s):
    s=s.replace(r'\&','&').replace(r'\_','_').replace(r'\%','%').replace(r'\$','$').replace(r'~',' ')
    s=re.sub(r'\\textbf\{([^{}]*)\}',lambda m:'<b>'+html.escape(m.group(1))+'</b>',s)
    s=re.sub(r'\\emph\{([^{}]*)\}',lambda m:'<i>'+html.escape(m.group(1))+'</i>',s)
    s=re.sub(r'\\textit\{([^{}]*)\}',lambda m:'<i>'+html.escape(m.group(1))+'</i>',s)
    s=re.sub(r'\\texttt\{([^{}]*)\}',lambda m:'<font name="Courier">'+html.escape(m.group(1))+'</font>',s)
    s=s.replace(r'\ref{tab:layers}','1')
    s=re.sub(r'\\[a-zA-Z]+\*?(?:\[[^\]]*\])?', '', s)
    return html.escape(s, quote=False).replace('&lt;b&gt;','<b>').replace('&lt;/b&gt;','</b>').replace('&lt;i&gt;','<i>').replace('&lt;/i&gt;','</i>').replace('&lt;font name=&quot;Courier&quot;&gt;','<font name="Courier">').replace('&lt;/font&gt;','</font>').replace('\n',' ').strip()

W,H=letter; L=48; R=48; GAP=18; COL=(W-L-R-GAP)/2; BOTTOM=43; TITLE_BOTTOM=H-2.88*72; TOP=H-.92*72
styles={
 'title':ParagraphStyle('title',fontName='Helvetica-Bold',fontSize=16.5,leading=19.2,alignment=TA_CENTER,spaceAfter=5),
 'author':ParagraphStyle('author',fontName='Times-Roman',fontSize=8.8,leading=10.5,alignment=TA_CENTER,spaceAfter=0),
 'abshead':ParagraphStyle('abshead',fontName='Times-Bold',fontSize=9,leading=10.5,spaceAfter=2,keepWithNext=True),
 'abstract':ParagraphStyle('abstract',fontName='Times-Roman',fontSize=8.6,leading=10.15,alignment=TA_JUSTIFY,spaceAfter=5),
 'keywords':ParagraphStyle('keywords',fontName='Times-Roman',fontSize=8.4,leading=10,alignment=TA_LEFT,spaceAfter=5),
 'section':ParagraphStyle('section',fontName='Times-Bold',fontSize=10,leading=11.5,spaceBefore=6,spaceAfter=3,keepWithNext=True),
 'body':ParagraphStyle('body',fontName='Times-Roman',fontSize=8.5,leading=10.05,alignment=TA_JUSTIFY,spaceAfter=4),
 'item':ParagraphStyle('item',fontName='Times-Roman',fontSize=8.35,leading=9.9,alignment=TA_JUSTIFY,spaceAfter=1),
 'tablehead':ParagraphStyle('tablehead',fontName='Times-Bold',fontSize=7.8,leading=9,alignment=TA_LEFT),
 'tablecell':ParagraphStyle('tablecell',fontName='Times-Roman',fontSize=7.7,leading=9,alignment=TA_LEFT),
}
class AbstractDoc(BaseDocTemplate):
    def __init__(self,filename):
        title=re.search(r'\\title\{([^}]*)\}',source).group(1)
        names=re.findall(r'\\author\{([^}]*)\}',source)
        super().__init__(filename,pagesize=letter,leftMargin=L,rightMargin=R,topMargin=.58*72,bottomMargin=BOTTOM,title=title,author=', '.join(names),subject='Two-page ACM-style abstract')
        tf=Frame(L,TITLE_BOTTOM,W-L-R,TOP-TITLE_BOTTOM,id='title',leftPadding=0,rightPadding=0,topPadding=0,bottomPadding=0)
        fl=Frame(L,BOTTOM,COL,TITLE_BOTTOM-BOTTOM-5,id='first-left',leftPadding=0,rightPadding=0,topPadding=0,bottomPadding=0)
        fr=Frame(L+COL+GAP,BOTTOM,COL,TITLE_BOTTOM-BOTTOM-5,id='first-right',leftPadding=0,rightPadding=0,topPadding=0,bottomPadding=0)
        sl=Frame(L,BOTTOM,COL,H-1.25*72-BOTTOM,id='second-left',leftPadding=0,rightPadding=0,topPadding=0,bottomPadding=0)
        sr=Frame(L+COL+GAP,BOTTOM,COL,H-1.25*72-BOTTOM,id='second-right',leftPadding=0,rightPadding=0,topPadding=0,bottomPadding=0)
        self.addPageTemplates([PageTemplate(id='First',frames=[tf,fl,fr],onPage=self.draw_page),PageTemplate(id='Later',frames=[sl,sr],onPage=self.draw_page)])
    def draw_page(self,c,doc):
        c.saveState()
        if doc.page>1:
            c.setFont('Times-Roman',6.5); c.setFillColor(colors.HexColor('#444444')); c.drawCentredString(W/2,H-.85*72,'Abdallah Walid Sayed, Ahmed Yehia Mohamed, Abdelrahaman Mahmoud Hanfy, Emam Mohamed Emam, Eslam Sayed Morsy, and Ahmed Mahmoud Medhat'); c.drawCentredString(W/2,25,str(doc.page))
        c.restoreState()

authors=re.findall(r'\\author\{([^}]*)\}',source)
story=[Paragraph(inline(re.search(r'\\title\{([^}]*)\}',source).group(1)),styles['title'])]
story.extend(Paragraph(inline(author),styles['author']) for author in authors)
story.append(Spacer(1,5)); story.append(NextPageTemplate('Later'))
abstract=re.search(r'\\begin\{abstract\}(.*?)\\end\{abstract\}',source,re.S).group(1).strip()
keywords=re.search(r'\\keywords\{([^}]*)\}',source).group(1)
story += [Paragraph('Abstract',styles['abshead']),Paragraph(inline(abstract),styles['abstract']),Paragraph('<b>Keywords</b><br/>'+inline(keywords),styles['keywords'])]
body=source.split('\\maketitle',1)[1].split('\\end{document}',1)[0]
sections=re.split(r'\\section\{([^}]*)\}',body)
def add_plain(text):
    for para in re.split(r'\n\s*\n',text.strip()):
        if para.strip(): story.append(Paragraph(inline(para.strip()),styles['body']))
def add_table(block):
    caption=re.search(r'\\caption\{([^}]*)\}',block)
    parts=[]
    if caption: parts.append(Paragraph('<b>Table 1:</b> '+inline(caption.group(1)),styles['tablehead']))
    tab=re.search(r'\\begin\{tabular\}\{[^}]*\}(.*?)\\end\{tabular\}',block,re.S)
    if not tab:return
    rows=[]
    for row in re.split(r'\\\\',tab.group(1)):
        row=row.strip()
        if row:
            cells=[c.strip() for c in row.split('&')]
            rows.append([Paragraph(inline(c),styles['tablehead'] if not rows else styles['tablecell']) for c in cells])
    if rows:
        t=Table(rows,colWidths=[COL*.28,COL*.72],hAlign='LEFT')
        t.setStyle(TableStyle([('LINEABOVE',(0,0),(-1,0),.45,colors.black),('LINEBELOW',(0,0),(-1,0),.35,colors.black),('LINEBELOW',(0,-1),(-1,-1),.45,colors.black),('VALIGN',(0,0),(-1,-1),'TOP'),('LEFTPADDING',(0,0),(-1,-1),3),('RIGHTPADDING',(0,0),(-1,-1),3),('TOPPADDING',(0,0),(-1,-1),2),('BOTTOMPADDING',(0,0),(-1,-1),2)]))
        parts.extend([t,Spacer(1,4)])
        story.append(KeepTogether(parts))
for idx in range(1,len(sections),2):
    heading=sections[idx].strip(); content=sections[idx+1]; secno=idx//2+1
    if heading=='Architecture and Android Concepts': story.append(FrameBreak())
    if heading=='Planned Evaluation': story.append(PageBreak())
    if heading=='Conclusion': story.append(FrameBreak())
    story.append(Paragraph(f'{secno} &nbsp; {html.escape(heading)}',styles['section']))
    token=re.compile(r'\\begin\{itemize\}|\\begin\{table\}|\\paragraph\{([^}]*)\}')
    pos=0
    while True:
        match=token.search(content,pos)
        if not match:
            add_plain(content[pos:]); break
        add_plain(content[pos:match.start()])
        if match.group(0)==r'\begin{itemize}':
            end=content.find(r'\end{itemize}',match.end()); block=content[match.end():end]
            entries=re.findall(r'\\item\s*(.*?)(?=\\item|\Z)',block,re.S)
            items=[ListItem(Paragraph(inline(e.strip()),styles['item']),leftIndent=9) for e in entries if e.strip()]
            story.append(ListFlowable(items,bulletType='bullet',leftIndent=11,bulletFontName='Times-Roman',bulletFontSize=7,spaceAfter=4)); pos=end+len(r'\end{itemize}')
        elif match.group(0)==r'\begin{table}':
            end=content.find(r'\end{table}',match.end()); add_table(content[match.start():end]); pos=end+len(r'\end{table}')
        else:
            label=match.group(1).strip(); nxt=token.search(content,match.end()); end=nxt.start() if nxt else len(content)
            story.append(Paragraph(f'<i>{inline(label)}</i> {inline(content[match.end():end].strip())}',styles['body'])); pos=end
AbstractDoc('docs/abstract.pdf').build(story)
print('Built named ACM-style PDF from abstract.tex content')
