#!/usr/bin/env python3
"""
Builds Lab_Report.docx from Lab_Report.md.

Renders a clean Word document that satisfies the CSE 434 submission
requirements (cover info + Introduction describing RMI & multithreading,
code snippets, screenshot placeholders, references).

Usage:
    python3 scripts/build_lab_report_docx.py
"""

from __future__ import annotations

import re
from datetime import date
from pathlib import Path

from docx import Document
from docx.enum.style import WD_STYLE_TYPE
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.shared import Pt, Cm, Inches, RGBColor


ROOT = Path(__file__).resolve().parent.parent
MD_PATH = ROOT / "Lab_Report.md"
DOCX_PATH = ROOT / "Lab_Report.docx"


def add_custom_styles(doc: Document) -> None:
    """Configure named styles used by the renderer."""
    styles = doc.styles

    # Body base
    normal = styles["Normal"]
    normal.font.name = "Calibri"
    normal.font.size = Pt(11)

    # Headings
    for level, size in [(1, 18), (2, 14), (3, 12)]:
        try:
            heading = styles[f"Heading {level}"]
            heading.font.name = "Calibri"
            heading.font.size = Pt(size)
            heading.font.bold = True
            heading.font.color.rgb = RGBColor(0x1F, 0x3A, 0x5F)
        except KeyError:
            pass

    # Code style
    if "ReportCode" not in [s.name for s in styles]:
        code = styles.add_style("ReportCode", WD_STYLE_TYPE.PARAGRAPH)
        code.font.name = "Consolas"
        code.font.size = Pt(9)
        code.paragraph_format.left_indent = Cm(0.5)
        code.paragraph_format.space_before = Pt(2)
        code.paragraph_format.space_after = Pt(2)
        code.font.color.rgb = RGBColor(0x20, 0x20, 0x20)


def write_inline(paragraph, text: str) -> None:
    """Write a piece of inline text honouring `code`, *italic*, **bold**."""
    # Tokenise on backticks, single asterisks, double asterisks.
    tokens = re.split(r"(`[^`]*`|\*\*[^*]+\*\*|\*[^*]+\*)", text)
    for tok in tokens:
        if not tok:
            continue
        if tok.startswith("`") and tok.endswith("`"):
            run = paragraph.add_run(tok[1:-1])
            run.font.name = "Consolas"
            run.font.size = Pt(10)
        elif tok.startswith("**") and tok.endswith("**"):
            run = paragraph.add_run(tok[2:-2])
            run.bold = True
        elif tok.startswith("*") and tok.endswith("*"):
            run = paragraph.add_run(tok[1:-1])
            run.italic = True
        else:
            paragraph.add_run(tok)


def add_code_block(doc: Document, code: str, language: str | None = None) -> None:
    """Render a fenced code block as a single styled paragraph."""
    for line in code.splitlines():
        if line.strip() == "":
            doc.add_paragraph("", style="ReportCode")
        else:
            p = doc.add_paragraph(style="ReportCode")
            run = p.add_run(line)
            run.font.name = "Consolas"
            run.font.size = Pt(9)


def add_hr(doc: Document) -> None:
    """Insert a thin horizontal rule (uses an empty paragraph with bottom border)."""
    p = doc.add_paragraph()
    pPr = p._p.get_or_add_pPr()
    from docx.oxml.ns import qn
    from docx.oxml import OxmlElement
    pBdr = OxmlElement("w:pBdr")
    bottom = OxmlElement("w:bottom")
    bottom.set(qn("w:val"), "single")
    bottom.set(qn("w:sz"), "6")
    bottom.set(qn("w:space"), "1")
    bottom.set(qn("w:color"), "888888")
    pBdr.append(bottom)
    pPr.append(pBdr)


IMG_RE = re.compile(r"!\[([^\]]*)\]\(([^)]+)\)")


def add_inline_with_images(paragraph, text: str, doc: Document) -> None:
    """Render text containing ![alt](path) tokens: inline images get
    their own centered paragraph; surrounding text is appended normally."""
    cursor = 0
    for m in IMG_RE.finditer(text):
        before = text[cursor:m.start()]
        if before.strip():
            write_inline(paragraph, before)
        rel_path = m.group(2).strip()
        img_path = (ROOT / rel_path).resolve()
        if img_path.exists():
            # Open a new paragraph for the image and a caption.
            img_para = doc.add_paragraph()
            img_para.alignment = WD_ALIGN_PARAGRAPH.CENTER
            img_para.add_run().add_picture(str(img_path), width=Inches(6.2))
            cap = doc.add_paragraph()
            cap.alignment = WD_ALIGN_PARAGRAPH.CENTER
            run = cap.add_run("Figure: " + m.group(1))
            run.italic = True
            run.font.size = Pt(9)
            run.font.color.rgb = RGBColor(0x6B, 0x73, 0x84)
        cursor = m.end()
    tail = text[cursor:]
    if tail.strip():
        write_inline(paragraph, tail)


def render_table_simple(doc: Document, header: list[str], rows: list[list[str]]) -> None:
    """Render a tiny Markdown pipe-table."""
    table = doc.add_table(rows=1 + len(rows), cols=len(header))
    table.style = "Light Grid Accent 1"
    for j, h in enumerate(header):
        cell = table.rows[0].cells[j]
        cell.text = ""
        write_inline(cell.paragraphs[0], h)
        for run in cell.paragraphs[0].runs:
            run.bold = True
    for i, row in enumerate(rows, start=1):
        for j, val in enumerate(row):
            cell = table.rows[i].cells[j]
            cell.text = ""
            write_inline(cell.paragraphs[0], val)


def md_to_docx(md: str) -> Document:
    doc = Document()
    add_custom_styles(doc)

    # Title page -----------------------------------------------------------
    title = doc.add_paragraph()
    title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = title.add_run("LAB REPORT")
    run.bold = True
    run.font.size = Pt(26)
    run.font.color.rgb = RGBColor(0x1F, 0x3A, 0x5F)

    subtitle = doc.add_paragraph()
    subtitle.alignment = WD_ALIGN_PARAGRAPH.CENTER
    srun = subtitle.add_run(
        "Distributed Attendance Management System using Java RMI & Multithreading"
    )
    srun.italic = True
    srun.font.size = Pt(13)

    doc.add_paragraph("")  # spacer

    # Cover info block
    cover = doc.add_table(rows=8, cols=2)
    cover.style = "Light List Accent 1"
    cover_rows = [
        ("Course", "Parallel Processing and Distributed System Lab"),
        ("Course Code", "CSE 434"),
        ("Experiment", "Distributed Attendance Management System (Java RMI + Multithreading)"),
        ("Student Name", "________________________________"),
        ("Student ID", "________________________________"),
        ("Section", "________________________________"),
        ("Semester", "8th"),
        ("Date of Submission", date.today().strftime("%B %d, %Y")),
    ]
    for i, (k, v) in enumerate(cover_rows):
        cover.rows[i].cells[0].text = ""
        cover.rows[i].cells[1].text = ""
        kp = cover.rows[i].cells[0].paragraphs[0]
        kr = kp.add_run(k)
        kr.bold = True
        write_inline(cover.rows[i].cells[1].paragraphs[0], v)

    doc.add_page_break()

    # ---------------------------------------------------------------------------
    # Body rendering
    # ---------------------------------------------------------------------------
    lines = md.splitlines()
    i = 0
    in_code = False
    code_buf: list[str] = []
    code_lang: str | None = None

    # Skip the original cover header in the markdown (we already made a title page)
    skip_until_first_h1 = True
    skipped_intro_block = False

    while i < len(lines):
        line = lines[i]
        stripped = line.strip()

        # Skip the original front-matter block (lines 1..start of "## 1. Title")
        if skip_until_first_h1 and stripped.startswith("## 1."):
            skip_until_first_h1 = False
            # fall through to render this heading

        if skip_until_first_h1:
            i += 1
            continue

        # Code fence
        if stripped.startswith("```"):
            if not in_code:
                in_code = True
                code_buf = []
                code_lang = stripped[3:].strip() or None
            else:
                add_code_block(doc, "\n".join(code_buf), code_lang)
                in_code = False
                code_buf = []
                code_lang = None
            i += 1
            continue
        if in_code:
            code_buf.append(line)
            i += 1
            continue

        # Horizontal rule
        if re.match(r"^-{3,}$", stripped):
            add_hr(doc)
            i += 1
            continue

        # Headings
        m = re.match(r"^(#{1,6})\s+(.*)$", stripped)
        if m:
            level = len(m.group(1))
            text = m.group(2).strip()
            p = doc.add_heading(text, level=min(level, 3))
            i += 1
            continue

        # Markdown table (very small parser - assume contiguous pipes)
        if "|" in stripped and i + 1 < len(lines) and re.match(r"^\|?[-:\s|]+\|?$", lines[i + 1].strip()):
            header_cells = [c.strip() for c in stripped.strip("|").split("|")]
            i += 2  # skip header + separator
            rows = []
            while i < len(lines) and "|" in lines[i] and lines[i].strip():
                rows.append([c.strip() for c in lines[i].strip().strip("|").split("|")])
                i += 1
            render_table_simple(doc, header_cells, rows)
            continue

        # Block quote
        if stripped.startswith(">"):
            text = stripped[1:].strip()
            p = doc.add_paragraph(style="Intense Quote" if "Intense Quote" in [s.name for s in doc.styles] else None)
            write_inline(p, text)
            i += 1
            continue

        # Lists (ordered + unordered)
        if re.match(r"^\d+\.\s+", stripped):
            text = re.sub(r"^\d+\.\s+", "", stripped)
            p = doc.add_paragraph(style="List Number")
            write_inline(p, text)
            i += 1
            continue
        if re.match(r"^[-*]\s+", stripped):
            text = re.sub(r"^[-*]\s+", "", stripped)
            p = doc.add_paragraph(style="List Bullet")
            write_inline(p, text)
            i += 1
            continue

        # Blank line
        if stripped == "":
            doc.add_paragraph("")
            i += 1
            continue

        # Image-only line: ![alt](path)
        if IMG_RE.fullmatch(stripped):
            add_inline_with_images(doc.add_paragraph(), stripped, doc)
            i += 1
            continue

        # Default paragraph (may also contain inline images)
        p = doc.add_paragraph()
        if IMG_RE.search(stripped):
            add_inline_with_images(p, line, doc)
        else:
            write_inline(p, line)
        i += 1

    return doc


def main() -> None:
    if not MD_PATH.exists():
        raise SystemExit(f"Cannot find {MD_PATH}")
    md = MD_PATH.read_text(encoding="utf-8")
    doc = md_to_docx(md)
    DOCX_PATH.write_bytes(b"")  # truncate
    doc.save(DOCX_PATH)
    size_kb = DOCX_PATH.stat().st_size / 1024
    print(f"[docx] wrote {DOCX_PATH}  ({size_kb:.1f} KB)")


if __name__ == "__main__":
    main()