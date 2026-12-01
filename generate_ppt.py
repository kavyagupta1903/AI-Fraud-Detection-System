import os
from pptx import Presentation
from pptx.util import Inches, Pt
from pptx.enum.text import PP_ALIGN, MSO_ANCHOR
from pptx.dml.color import RGBColor
from pptx.enum.shapes import MSO_SHAPE


def create_deck():
    prs = Presentation()
    prs.slide_width = Inches(13.333)
    prs.slide_height = Inches(7.5)

    # Executive Fintech Color Palette (Stripe / AWS / McKinsey dark-navy enterprise theme)
    COLOR_BG = RGBColor(11, 19, 41)            # Deep Navy (#0b1329)
    COLOR_CARD = RGBColor(23, 37, 65)          # Slate Navy (#172541)
    COLOR_CARD_ALT = RGBColor(18, 30, 54)      # Darker Slate (#121e36)
    COLOR_CARD_BORDER = RGBColor(51, 65, 85)   # Border Slate (#334155)
    COLOR_PRIMARY = RGBColor(56, 189, 248)     # Electric Sky (#38bdf8)
    COLOR_ACCENT = RGBColor(6, 182, 212)       # Cyan (#06b6d4)
    COLOR_SUCCESS = RGBColor(16, 185, 129)     # Emerald (#10b981)
    COLOR_WARNING = RGBColor(245, 158, 11)     # Amber (#f59e0b)
    COLOR_DANGER = RGBColor(239, 68, 68)       # Crimson (#ef4444)
    COLOR_PURPLE = RGBColor(168, 85, 247)      # Violet (#a855f7)
    COLOR_TEXT_MAIN = RGBColor(248, 250, 252)  # crisp White (#f8fafc)
    COLOR_TEXT_MUTED = RGBColor(148, 163, 184) # Slate Gray (#94a3b8)
    COLOR_CODE_BG = RGBColor(15, 23, 42)       # Code Navy (#0f172a)

    blank_layout = prs.slide_layouts[6]
    TOTAL_SLIDES = 12

    def set_slide_background(slide):
        bg = slide.shapes.add_shape(MSO_SHAPE.RECTANGLE, 0, 0, prs.slide_width, prs.slide_height)
        bg.fill.solid()
        bg.fill.fore_color.rgb = COLOR_BG
        bg.line.fill.background()

        # Subtle top accent stripe
        top_bar = slide.shapes.add_shape(MSO_SHAPE.RECTANGLE, 0, 0, prs.slide_width, Inches(0.06))
        top_bar.fill.solid()
        top_bar.fill.fore_color.rgb = COLOR_PRIMARY
        top_bar.line.fill.background()
        return bg

    def add_footer(slide, slide_num):
        footer_line = slide.shapes.add_shape(
            MSO_SHAPE.RECTANGLE, Inches(0.8), Inches(7.08), Inches(11.733), Inches(0.015)
        )
        footer_line.fill.solid()
        footer_line.fill.fore_color.rgb = COLOR_CARD_BORDER
        footer_line.line.fill.background()

        tb_left = slide.shapes.add_textbox(Inches(0.8), Inches(7.12), Inches(8.0), Inches(0.28))
        tf_l = tb_left.text_frame
        tf_l.margin_left = tf_l.margin_top = tf_l.margin_right = tf_l.margin_bottom = 0
        p_l = tf_l.paragraphs[0]
        p_l.text = "FraudShield AI  |  Enterprise Standard Java Fraud Detection & Prevention Architecture"
        p_l.font.size = Pt(9.5)
        p_l.font.color.rgb = COLOR_TEXT_MUTED

        tb_right = slide.shapes.add_textbox(Inches(10.5), Inches(7.12), Inches(2.033), Inches(0.28))
        tf_r = tb_right.text_frame
        tf_r.margin_left = tf_r.margin_top = tf_r.margin_right = tf_r.margin_bottom = 0
        p_r = tf_r.paragraphs[0]
        p_r.alignment = PP_ALIGN.RIGHT
        p_r.text = f"{slide_num:02d} / {TOTAL_SLIDES:02d}"
        p_r.font.size = Pt(9.5)
        p_r.font.bold = True
        p_r.font.color.rgb = COLOR_PRIMARY

    def add_header(slide, slide_num, title_text, category="FRAUDSHIELD AI | FINTECH ARCHITECTURE"):
        header_box = slide.shapes.add_textbox(Inches(0.8), Inches(0.35), Inches(11.733), Inches(0.95))
        tf = header_box.text_frame
        tf.word_wrap = True
        tf.margin_left = tf.margin_top = tf.margin_right = tf.margin_bottom = 0

        p_cat = tf.paragraphs[0]
        p_cat.text = category.upper()
        p_cat.font.size = Pt(10.5)
        p_cat.font.bold = True
        p_cat.font.color.rgb = COLOR_ACCENT

        p_title = tf.add_paragraph()
        p_title.text = title_text
        p_title.font.size = Pt(24)
        p_title.font.bold = True
        p_title.font.color.rgb = COLOR_TEXT_MAIN
        p_title.space_before = Pt(2)

        add_footer(slide, slide_num)

    def add_card(slide, left, top, width, height, title, items, border_color=COLOR_CARD_BORDER, title_color=COLOR_PRIMARY, body_font_size=11.5):
        card = slide.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, left, top, width, height)
        card.fill.solid()
        card.fill.fore_color.rgb = COLOR_CARD
        card.line.color.rgb = border_color
        card.line.width = Pt(1.5)

        # Top pill accent bar inside card
        accent_strip = slide.shapes.add_shape(
            MSO_SHAPE.RECTANGLE, left + Inches(0.24), top + Inches(0.16), Inches(0.55), Inches(0.05)
        )
        accent_strip.fill.solid()
        accent_strip.fill.fore_color.rgb = title_color
        accent_strip.line.fill.background()

        tb = slide.shapes.add_textbox(left + Inches(0.24), top + Inches(0.28), width - Inches(0.48), height - Inches(0.42))
        tf = tb.text_frame
        tf.word_wrap = True
        tf.margin_left = tf.margin_top = tf.margin_right = tf.margin_bottom = 0

        p_title = tf.paragraphs[0]
        p_title.text = title
        p_title.font.size = Pt(15.5)
        p_title.font.bold = True
        p_title.font.color.rgb = title_color

        for item in items:
            p = tf.add_paragraph()
            p.text = "•  " + item
            p.font.size = Pt(body_font_size)
            p.font.color.rgb = COLOR_TEXT_MAIN
            p.space_before = Pt(8)
        return card

    # ==========================================
    # SLIDE 1: TITLE SLIDE
    # ==========================================
    s1 = prs.slides.add_slide(blank_layout)
    set_slide_background(s1)
    add_footer(s1, 1)

    banner = s1.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, Inches(0.8), Inches(0.95), Inches(11.733), Inches(5.65))
    banner.fill.solid()
    banner.fill.fore_color.rgb = COLOR_CARD
    banner.line.color.rgb = COLOR_PRIMARY
    banner.line.width = Pt(2.0)

    tb1 = s1.shapes.add_textbox(Inches(1.25), Inches(1.35), Inches(10.8), Inches(3.7))
    tf1 = tb1.text_frame
    tf1.word_wrap = True

    p_badge = tf1.paragraphs[0]
    p_badge.text = "ENTERPRISE FINTECH ARCHITECTURE & REAL-TIME RISK INTELLIGENCE"
    p_badge.font.size = Pt(12)
    p_badge.font.bold = True
    p_badge.font.color.rgb = COLOR_ACCENT

    p_main = tf1.add_paragraph()
    p_main.text = "FraudShield AI"
    p_main.font.size = Pt(48)
    p_main.font.bold = True
    p_main.font.color.rgb = COLOR_TEXT_MAIN
    p_main.space_before = Pt(10)

    p_sub = tf1.add_paragraph()
    p_sub.text = "AI-Powered Fraud Detection & Prevention System in Financial Transactions"
    p_sub.font.size = Pt(19)
    p_sub.font.color.rgb = COLOR_PRIMARY
    p_sub.space_before = Pt(6)

    p_divider = tf1.add_paragraph()
    p_divider.text = "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
    p_divider.font.size = Pt(10)
    p_divider.font.color.rgb = COLOR_CARD_BORDER
    p_divider.space_before = Pt(14)

    p_meta = tf1.add_paragraph()
    p_meta.text = (
        "Core Stack: Standard Java (JDK 21/26)  |  Embedded Tomcat 10 + JSP/JSTL  |  Pure JDBC Connection Pool\n"
        "Intelligence: Haversine Travel Velocity  •  Gaussian Z-Score ML  •  Luhn/BIN Tiering  •  Mule Account Graph\n"
        "Compliance: Immutable Audit Trail  •  FinCEN SAR Form 111 Exporter  •  13/13 Automated JUnit 5 Tests Passing"
    )
    p_meta.font.size = Pt(12)
    p_meta.font.color.rgb = COLOR_TEXT_MUTED
    p_meta.space_before = Pt(10)

    # Bottom highlight pills inside title card
    pills = [
        ("SUB-5MS INFERENCE", "Async Worker Pool", COLOR_PRIMARY),
        ("ZERO-ORM PURE JDBC", "ACID Pool + PreparedStmt", COLOR_ACCENT),
        ("FINCEN SAR READY", "Form 111 & RFC 4180 CSV", COLOR_SUCCESS),
        ("13/13 JUNIT PASSING", "Full E2E Verification", COLOR_WARNING),
    ]
    for i, (pill_h, pill_s, pill_c) in enumerate(pills):
        px = Inches(1.25 + i * 2.75)
        pbox = s1.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, px, Inches(5.35), Inches(2.55), Inches(0.88))
        pbox.fill.solid()
        pbox.fill.fore_color.rgb = COLOR_CODE_BG
        pbox.line.color.rgb = pill_c
        pbox.line.width = Pt(1.2)

        ptb = s1.shapes.add_textbox(px + Inches(0.14), Inches(5.45), Inches(2.27), Inches(0.68))
        ptf = ptb.text_frame
        ptf.word_wrap = True
        ptf.margin_left = ptf.margin_top = ptf.margin_right = ptf.margin_bottom = 0
        pp1 = ptf.paragraphs[0]
        pp1.text = pill_h
        pp1.font.size = Pt(11)
        pp1.font.bold = True
        pp1.font.color.rgb = pill_c
        pp2 = ptf.add_paragraph()
        pp2.text = pill_s
        pp2.font.size = Pt(10)
        pp2.font.color.rgb = COLOR_TEXT_MUTED
        pp2.space_before = Pt(2)

    # ==========================================
    # SLIDE 2: EXECUTIVE SUMMARY & PROBLEM LANDSCAPE
    # ==========================================
    s2 = prs.slides.add_slide(blank_layout)
    set_slide_background(s2)
    add_header(s2, 2, "Executive Summary & Problem Landscape", "Market Dynamics & Industry Risk")

    add_card(s2, Inches(0.8), Inches(1.5), Inches(3.65), Inches(5.3),
             "The $32B+ Fraud Threat",
             [
                 "Global financial fraud losses exceed $32B+ annually across card and wire payment rails.",
                 "Rapid growth of Card-Not-Present (CNP) attacks, stolen BINs, and prepaid card laundering.",
                 "Organized mule syndicates execute coordinated fan-in funnels across jurisdictions.",
                 "Severe chargeback liability, regulatory penalties, and customer trust erosion."
             ], border_color=COLOR_DANGER, title_color=COLOR_DANGER)

    add_card(s2, Inches(4.84), Inches(1.5), Inches(3.65), Inches(5.3),
             "Limitations of Legacy Engines",
             [
                 "Static IF-ELSE threshold rules break down against polymorphic attack tactics.",
                 "High false-positive rates (up to 15%) block legitimate high-value customer orders.",
                 "T+1 batch settlement reviews are blind to irreversible instant wire transfers.",
                 "Zero explainability: black-box scores lack auditable risk factor attribution."
             ], border_color=COLOR_WARNING, title_color=COLOR_WARNING)

    add_card(s2, Inches(8.88), Inches(1.5), Inches(3.65), Inches(5.3),
             "The Executive Mandate",
             [
                 "Pre-clearing real-time risk scoring (< 10 ms) decoupled from user latency.",
                 "Multivariate anomaly scoring combining statistics, geography, and graph topology.",
                 "Clear feature attribution explaining WHY every transaction is flagged or blocked.",
                 "Immutable chain-of-custody logging and FinCEN SAR Form 111 readiness."
             ], border_color=COLOR_SUCCESS, title_color=COLOR_SUCCESS)

    # ==========================================
    # SLIDE 3: THE FRAUDSHIELD SOLUTION & VALUE PROPOSITION
    # ==========================================
    s3 = prs.slides.add_slide(blank_layout)
    set_slide_background(s3)
    add_header(s3, 3, "The FraudShield Solution & Value Proposition", "Architectural Innovation")

    add_card(s3, Inches(0.8), Inches(1.5), Inches(3.65), Inches(5.3),
             "Hybrid AI & Graph Intelligence",
             [
                 "Swappable FraudDetectionEngine strategies via EngineFactory (Rule, ML, Hybrid).",
                 "Spherical Haversine physics detects impossible travel velocities (> 900 km/h).",
                 "ISO/IEC 7812 Luhn MOD-10 validation and BIN tiering (Credit, Debit, Prepaid, Virtual).",
                 "AccountRelationshipGraph isolates 3+ source fan-in mule funnels & cyclic rings."
             ], border_color=COLOR_PRIMARY, title_color=COLOR_PRIMARY)

    add_card(s3, Inches(4.84), Inches(1.5), Inches(3.65), Inches(5.3),
             "Industrial Standard Java Core",
             [
                 "100% Standard Java OOP: abstract Transaction, CreditCardTransaction, WireTransaction.",
                 "Producer-Consumer pipeline with LinkedBlockingQueue & managed ThreadPoolExecutor.",
                 "Custom Pure JDBC DBConnectionPool with health checks and manual ACID commits.",
                 "Thread-safe metrics via AtomicInteger, DoubleAdder, and ConcurrentHashMap."
             ], border_color=COLOR_ACCENT, title_color=COLOR_ACCENT)

    add_card(s3, Inches(8.88), Inches(1.5), Inches(3.65), Inches(5.3),
             "Governance & Compliance Ready",
             [
                 "Zero-downtime threshold & ML feature weight tuning directly in Admin Console.",
                 "1-Click 50-Tx Synthetic Attack Simulator & live Simulation Lab with Chart.js.",
                 "Append-only AuditLogDAO prevents post-facto tampering of compliance records.",
                 "1-Click FinCEN SAR Form 111 compliance dossier & RFC 4180 CSV exports."
             ], border_color=COLOR_SUCCESS, title_color=COLOR_SUCCESS)

    # ==========================================
    # SLIDE 4: SYSTEM ARCHITECTURE & PROCESSING PIPELINE
    # ==========================================
    s4 = prs.slides.add_slide(blank_layout)
    set_slide_background(s4)
    add_header(s4, 4, "System Architecture & Processing Pipeline", "End-to-End Enterprise Topology")

    pipeline_stages = [
        ("1. Ingestion Layer", [
            "Servlets & REST API (/api/v1/*)",
            "CreditCard & Wire polymorphism",
            "Luhn MOD-10 & BIN check",
            "Device & IP normalization"
        ], COLOR_PRIMARY),
        ("2. Async Queue", [
            "LinkedBlockingQueue buffer",
            "4-Thread Worker Executor",
            "PriorityBlockingQueue triage",
            "Lock-free atomic counters"
        ], COLOR_ACCENT),
        ("3. AI Scoring Core", [
            "EngineFactory pattern",
            "MLAnomaly + RuleBased engines",
            "Haversine geo-velocity check",
            "AccountRelationshipGraph scan"
        ], COLOR_WARNING),
        ("4. JDBC & Audit", [
            "Custom DBConnectionPool",
            "PreparedStatement-only SQL",
            "Manual commit / rollback",
            "Immutable audit_logs & SAR"
        ], COLOR_SUCCESS)
    ]

    for idx, (p_title, p_items, p_col) in enumerate(pipeline_stages):
        x = Inches(0.8 + idx * 3.05)
        card = s4.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, x, Inches(1.5), Inches(2.58), Inches(4.15))
        card.fill.solid()
        card.fill.fore_color.rgb = COLOR_CARD
        card.line.color.rgb = p_col
        card.line.width = Pt(1.5)

        tb = s4.shapes.add_textbox(x + Inches(0.18), Inches(1.68), Inches(2.22), Inches(3.8))
        tf = tb.text_frame
        tf.word_wrap = True
        tf.margin_left = tf.margin_top = tf.margin_right = tf.margin_bottom = 0

        p = tf.paragraphs[0]
        p.text = p_title
        p.font.size = Pt(15)
        p.font.bold = True
        p.font.color.rgb = p_col

        for item in p_items:
            p2 = tf.add_paragraph()
            p2.text = "•  " + item
            p2.font.size = Pt(11.5)
            p2.font.color.rgb = COLOR_TEXT_MAIN
            p2.space_before = Pt(10)

        if idx < 3:
            arrow = s4.shapes.add_shape(
                MSO_SHAPE.CHEVRON, x + Inches(2.67), Inches(3.32), Inches(0.28), Inches(0.45)
            )
            arrow.fill.solid()
            arrow.fill.fore_color.rgb = COLOR_PRIMARY
            arrow.line.fill.background()

    bot_card = s4.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, Inches(0.8), Inches(5.88), Inches(11.733), Inches(0.95))
    bot_card.fill.solid()
    bot_card.fill.fore_color.rgb = COLOR_CODE_BG
    bot_card.line.color.rgb = COLOR_CARD_BORDER
    bot_card.line.width = Pt(1.2)

    tb_bot = s4.shapes.add_textbox(Inches(1.0), Inches(5.98), Inches(11.3), Inches(0.75))
    tf_bot = tb_bot.text_frame
    tf_bot.word_wrap = True
    p_b = tf_bot.paragraphs[0]
    p_b.text = "Non-Blocking Concurrency & Custom Exception Hierarchy:"
    p_b.font.size = Pt(12)
    p_b.font.bold = True
    p_b.font.color.rgb = COLOR_PRIMARY
    p_b2 = tf_bot.add_paragraph()
    p_b2.text = "Producer threads enqueue transactions immediately while FraudEvaluationWorker pools evaluate, score, persist via ACID JDBC transactions, and enqueue PriorityBlockingQueue alerts under FraudDetectionException / DatabaseException safeguards."
    p_b2.font.size = Pt(11)
    p_b2.font.color.rgb = COLOR_TEXT_MUTED
    p_b2.space_before = Pt(3)

    # ==========================================
    # SLIDE 5: ML ANOMALY ENGINE, GRAPH & LUHN INTELLIGENCE
    # ==========================================
    s5 = prs.slides.add_slide(blank_layout)
    set_slide_background(s5)
    add_header(s5, 5, "ML Anomaly Scoring, Luhn BIN & Graph Intelligence", "Multi-Layer Detection Math")

    features = [
        ("Amount Outlier (Z-Score)", "Weight: 0.30",
         "Gaussian Z = (x - μ) / σ against historical baseline. Values Z > 3.0 pass through adaptive sigmoid escalation.",
         COLOR_PRIMARY),
        ("Impossible Travel & Geo", "Weight: 0.25",
         "Haversine great-circle distance / elapsed time. Travel > 900 km/h triggers critical IMPOSSIBLE_TRAVEL_SPEED.",
         COLOR_DANGER),
        ("Device, IP & Luhn BIN", "Weight: 0.20",
         "Unrecognized device hashes, Tor exit ranges, ISO/IEC 7812 MOD-10 check failures (+0.50), and PREPAID card penalties.",
         COLOR_ACCENT),
        ("Velocity & Mule Graph", "Weight: 0.25",
         "Rapid multi-swipe burst ratios + AccountRelationshipGraph detecting 3+ source fan-in funnels & cyclic loops (≥ 0.85).",
         COLOR_WARNING)
    ]

    for idx, (f_title, f_weight, f_desc, f_col) in enumerate(features):
        x = Inches(0.8 + idx * 2.98)
        card = s5.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, x, Inches(1.5), Inches(2.8), Inches(4.0))
        card.fill.solid()
        card.fill.fore_color.rgb = COLOR_CARD
        card.line.color.rgb = f_col
        card.line.width = Pt(1.5)

        tb = s5.shapes.add_textbox(x + Inches(0.18), Inches(1.7), Inches(2.44), Inches(3.6))
        tf = tb.text_frame
        tf.word_wrap = True
        tf.margin_left = tf.margin_top = tf.margin_right = tf.margin_bottom = 0

        p1 = tf.paragraphs[0]
        p1.text = f_title
        p1.font.size = Pt(14)
        p1.font.bold = True
        p1.font.color.rgb = f_col

        p2 = tf.add_paragraph()
        p2.text = f_weight
        p2.font.size = Pt(16)
        p2.font.bold = True
        p2.font.color.rgb = COLOR_TEXT_MAIN
        p2.space_before = Pt(6)

        p3 = tf.add_paragraph()
        p3.text = f_desc
        p3.font.size = Pt(11.5)
        p3.font.color.rgb = COLOR_TEXT_MAIN
        p3.space_before = Pt(10)

    formula_box = s5.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, Inches(0.8), Inches(5.72), Inches(11.733), Inches(1.12))
    formula_box.fill.solid()
    formula_box.fill.fore_color.rgb = COLOR_CODE_BG
    formula_box.line.color.rgb = COLOR_CARD_BORDER
    formula_box.line.width = Pt(1.2)

    tb_f = s5.shapes.add_textbox(Inches(1.0), Inches(5.84), Inches(11.3), Inches(0.9))
    tf_f = tb_f.text_frame
    tf_f.word_wrap = True
    pf = tf_f.paragraphs[0]
    pf.text = "Composite Anomaly Score: RiskScore = max( Σ(Feature_i × Weight_i) + RailBaseRisk, GraphSyndicateScore )  ∈ [0.00, 1.00]"
    pf.font.size = Pt(13)
    pf.font.bold = True
    pf.font.color.rgb = COLOR_PRIMARY

    pf2 = tf_f.add_paragraph()
    pf2.text = "Decision Thresholds (Admin-Tunable):   Score < 0.70 → APPROVED   |   0.70 ≤ Score < 0.90 → UNDER REVIEW   |   Score ≥ 0.90 → BLOCKED"
    pf2.font.size = Pt(11.5)
    pf2.font.color.rgb = COLOR_TEXT_MAIN
    pf2.space_before = Pt(6)

    # ==========================================
    # SLIDE 6: USER FLOW: TRANSACTION INITIATION & REAL-TIME CHECKS
    # ==========================================
    s6 = prs.slides.add_slide(blank_layout)
    set_slide_background(s6)
    add_header(s6, 6, "User Flow: Payment Initiation & Real-Time Risk Checks", "Member Portal Experience")

    add_card(s6, Inches(0.8), Inches(1.5), Inches(3.65), Inches(5.3),
             "1. Multi-Rail Initiation",
             [
                 "User signs into /user/dashboard and opens /transactions/new.",
                 "Selects Credit Card (last 4, network, BIN tier, CVV, zip) or Wire Transfer (bank, SWIFT, beneficiary).",
                 "Captures amount, currency, location, IP address, and device fingerprint.",
                 "Instantiates CreditCardTransaction or WireTransaction subclass."
             ], border_color=COLOR_PRIMARY, title_color=COLOR_PRIMARY)

    add_card(s6, Inches(4.84), Inches(1.5), Inches(3.65), Inches(5.3),
             "2. Instant AI Scoring",
             [
                 "TransactionService dispatches payment into async/sync fraud evaluation.",
                 "Computes Luhn checksum, velocity window bursts, and Haversine travel speed.",
                 "Evaluates ML anomaly feature weights plus AccountRelationshipGraph edges.",
                 "Automatically raises Comparable FraudAlert into PriorityBlockingQueue."
             ], border_color=COLOR_ACCENT, title_color=COLOR_ACCENT)

    add_card(s6, Inches(8.88), Inches(1.5), Inches(3.65), Inches(5.3),
             "3. Transparent Ledger & Alerts",
             [
                 "Real-time ledger badges clearly show APPROVED, UNDER_REVIEW, or BLOCKED.",
                 "Dedicated /alerts stream ranks notices by CRITICAL, HIGH, MEDIUM severity.",
                 "Explicit AI reason codes (e.g., ML_AMOUNT_ANOMALY, IMPOSSIBLE_TRAVEL_SPEED).",
                 "Frictionless instant settlement for verified domestic transactions."
             ], border_color=COLOR_SUCCESS, title_color=COLOR_SUCCESS)

    # ==========================================
    # SLIDE 7: FRAUD DETECTION IN ACTION (DEMO SCENARIOS)
    # ==========================================
    s7 = prs.slides.add_slide(blank_layout)
    set_slide_background(s7)
    add_header(s7, 7, "Fraud Detection in Action: Live Scenario Breakdown", "Side-by-Side Decision Telemetry")

    add_card(s7, Inches(0.8), Inches(1.5), Inches(5.65), Inches(5.3),
             "Scenario A: Legitimate Domestic Card Swipe",
             [
                 "Transaction: $120.00 Retail purchase in New York, US (john_doe).",
                 "Payment Rail: Verified VISA CREDIT Card ending in 4242, valid CVV & Luhn.",
                 "Context: Known device fingerprint (dev-trusted), clean domestic IP.",
                 "Velocity & Geo: Normal baseline (0 recent bursts), zero location jump.",
                 "AI Risk Score: 0.08 (8% Risk)  →  APPROVED instantly.",
                 "Outcome: Zero checkout friction; persisted cleanly in H2 via Pure JDBC."
             ], border_color=COLOR_SUCCESS, title_color=COLOR_SUCCESS, body_font_size=12)

    add_card(s7, Inches(6.88), Inches(1.5), Inches(5.65), Inches(5.3),
             "Scenario B: Cross-Border Fraud & Mule Interception",
             [
                 "Transaction: $12,500+ Offshore Wire Transfer to MULE-BENEFICIARY-ALPHA.",
                 "Geo-Physics: Prior swipe in New York 1 hr earlier → Wire from Moscow / Lagos.",
                 "Haversine Telemetry: 7,510 km in 1.0 hr = 7,510 km/h (Supersonic Travel).",
                 "Graph & Feature Flags: IMPOSSIBLE_TRAVEL_SPEED + MULE_ACCOUNT_FAN_IN.",
                 "AI Risk Score: ≥ 0.95 (Critical Risk)  →  AUTOMATICALLY BLOCKED.",
                 "Outcome: Funds protected pre-clearing; CRITICAL alert + FinCEN SAR ready."
             ], border_color=COLOR_DANGER, title_color=COLOR_DANGER, body_font_size=12)

    # ==========================================
    # SLIDE 8: ADMIN CAPABILITIES & MODEL GOVERNANCE
    # ==========================================
    s8 = prs.slides.add_slide(blank_layout)
    set_slide_background(s8)
    add_header(s8, 8, "Admin Capabilities: Governance, Simulator & Live Stream", "Operations Control Center")

    add_card(s8, Inches(0.8), Inches(1.5), Inches(3.65), Inches(5.3),
             "Dynamic Risk & Weight Tuning",
             [
                 "Update Flag Threshold (0.70) and Block Threshold (0.90) with bounds validation.",
                 "Rebalance feature weights (Amount, Location, Device, Velocity) live.",
                 "Switch active engine: RULE_BASED, ML_ANOMALY, or HYBRID_ENSEMBLE.",
                 "AppConfig updates DB + ConcurrentHashMap across threads without restart."
             ], border_color=COLOR_PRIMARY, title_color=COLOR_PRIMARY)

    add_card(s8, Inches(4.84), Inches(1.5), Inches(3.65), Inches(5.3),
             "1-Click Attack Simulator & Lab",
             [
                 "Launch 50-transaction multi-vector attack bursts (impossible travel, bots, mules).",
                 "Interactive Fraud Simulation Lab tests hypothetical inputs in real time.",
                 "Chart.js Verdict Doughnut & 5-axis Feature Anomaly Radar visualizations.",
                 "REST API POST /api/v1/simulate & /api/v1/evaluate for external automation."
             ], border_color=COLOR_ACCENT, title_color=COLOR_ACCENT)

    add_card(s8, Inches(8.88), Inches(1.5), Inches(3.65), Inches(5.3),
             "Live Stream & Analyst Triage",
             [
                 "4-second flicker-free dashboard auto-polling streams live KPIs & verdicts.",
                 "Filterable queue: All, Under Review, Blocked, Approved transactions.",
                 "1-click analyst overrides: Approve & Clear, Investigate, or Block.",
                 "Automatically increments False Positive counters when overrides clear flags."
             ], border_color=COLOR_WARNING, title_color=COLOR_WARNING)

    # ==========================================
    # SLIDE 9: AUDIT TRAIL & FINCEN SAR COMPLIANCE
    # ==========================================
    s9 = prs.slides.add_slide(blank_layout)
    set_slide_background(s9)
    add_header(s9, 9, "Regulatory Compliance, Immutable Audit & FinCEN SAR", "Forensic Accountability")

    add_card(s9, Inches(0.8), Inches(1.5), Inches(3.65), Inches(5.3),
             "Append-Only Immutable Audit",
             [
                 "Dedicated audit_logs schema records every administrative action.",
                 "AuditLogDAO strictly prohibits edits (update/delete throw UnsupportedOperationException).",
                 "Captures action type, admin username, target transaction/config ID, timestamp.",
                 "Tamper-evident chain of custody for internal security & bank examiners."
             ], border_color=COLOR_PRIMARY, title_color=COLOR_PRIMARY)

    add_card(s9, Inches(4.84), Inches(1.5), Inches(3.65), Inches(5.3),
             "FinCEN SAR Form 111 Exporter",
             [
                 "Dedicated SarReportServlet mapped to GET /export/sar?transactionId=...",
                 "Generates print-ready official BSA/FinCEN Form 111 compliance dossiers.",
                 "Includes subject details, flagged rules narrative, geo-telemetry & dollar impact.",
                 "Automatically appends a SAR_GENERATED compliance event to audit_logs."
             ], border_color=COLOR_PURPLE, title_color=COLOR_PURPLE)

    add_card(s9, Inches(8.88), Inches(1.5), Inches(3.65), Inches(5.3),
             "RFC 4180 CSV Compliance Feeds",
             [
                 "One-click transaction ledger export at GET /export/transactions.",
                 "One-click forensic audit log export at GET /export/audit.",
                 "RFC 4180 escaped fields ensure clean ingestion by SIEM, Excel, and auditors.",
                 "Supports PCI-DSS, SOC 2, and FinCEN AML/BSA reporting workflows."
             ], border_color=COLOR_SUCCESS, title_color=COLOR_SUCCESS)

    # ==========================================
    # SLIDE 10: KEY METRICS & SYSTEM EVALUATION
    # ==========================================
    s10 = prs.slides.add_slide(blank_layout)
    set_slide_background(s10)
    add_header(s10, 10, "Key Metrics, Verification & API Telemetry", "Benchmarking & Test Coverage")

    metrics_cards = [
        ("< 5 ms", "Evaluation Latency", "Sub-second real-time scoring vs legacy batch delays.", COLOR_PRIMARY),
        ("13 / 13", "JUnit 5 Tests Pass", "100% pass rate verified cleanly in 1.423 seconds.", COLOR_SUCCESS),
        ("4 Pools", "Async Worker Threads", "Bounded LinkedBlockingQueue consumer throughput.", COLOR_ACCENT),
        ("5 Vectors", "Attack Simulation", "Domestic, Travel, Botnet, Offshore Mule & Prepaid.", COLOR_WARNING)
    ]

    for idx, (m_val, m_title, m_desc, m_col) in enumerate(metrics_cards):
        x = Inches(0.8 + idx * 2.98)
        card = s10.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, x, Inches(1.5), Inches(2.8), Inches(2.15))
        card.fill.solid()
        card.fill.fore_color.rgb = COLOR_CARD
        card.line.color.rgb = m_col
        card.line.width = Pt(1.5)

        tb = s10.shapes.add_textbox(x + Inches(0.18), Inches(1.66), Inches(2.44), Inches(1.85))
        tf = tb.text_frame
        tf.word_wrap = True
        tf.margin_left = tf.margin_top = tf.margin_right = tf.margin_bottom = 0

        p1 = tf.paragraphs[0]
        p1.text = m_val
        p1.font.size = Pt(30)
        p1.font.bold = True
        p1.font.color.rgb = m_col

        p2 = tf.add_paragraph()
        p2.text = m_title
        p2.font.size = Pt(13.5)
        p2.font.bold = True
        p2.font.color.rgb = COLOR_TEXT_MAIN
        p2.space_before = Pt(4)

        p3 = tf.add_paragraph()
        p3.text = m_desc
        p3.font.size = Pt(10.5)
        p3.font.color.rgb = COLOR_TEXT_MUTED
        p3.space_before = Pt(4)

    test_card = s10.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, Inches(0.8), Inches(3.88), Inches(11.733), Inches(2.92))
    test_card.fill.solid()
    test_card.fill.fore_color.rgb = COLOR_CARD
    test_card.line.color.rgb = COLOR_SUCCESS
    test_card.line.width = Pt(1.5)

    tb_t = s10.shapes.add_textbox(Inches(1.02), Inches(4.02), Inches(11.3), Inches(2.65))
    tf_t = tb_t.text_frame
    tf_t.word_wrap = True
    tf_t.margin_left = tf_t.margin_top = tf_t.margin_right = tf_t.margin_bottom = 0

    pt = tf_t.paragraphs[0]
    pt.text = "Automated JUnit 5 Suite (FraudDetectionSystemTest): 13/13 Verified Passing (1.423s)"
    pt.font.size = Pt(15)
    pt.font.bold = True
    pt.font.color.rgb = COLOR_SUCCESS

    test_lines = [
        "✔ Tests 1–4: OOP Polymorphism, EngineFactory Switching, Pure JDBC GenericDAO CRUD & Custom Exception Hierarchy",
        "✔ Tests 5–7: Async Producer-Consumer Pipeline, PriorityBlockingQueue Alert Triage & False-Positive Counter Updates",
        "✔ Tests 8–10: Haversine Impossible Travel Speed (>900 km/h), Gaussian Z-Score Anomaly & Immutable AuditLogDAO",
        "✔ Test 11: ISO/IEC 7812 Luhn Checksum Validation & BIN Card Tiering (CREDIT vs PREPAID Penalty)",
        "✔ Test 12: AccountRelationshipGraph Mule Account Fan-In Detection (3+ Distinct Sources Funneling Beneficiary)",
        "✔ Test 13: TrafficSimulationService Multi-Vector Batch Generation & Evaluation Pipeline"
    ]
    for tl in test_lines:
        p = tf_t.add_paragraph()
        p.text = tl
        p.font.size = Pt(11)
        p.font.color.rgb = COLOR_TEXT_MAIN
        p.space_before = Pt(5)

    # ==========================================
    # SLIDE 11: FUTURE ROADMAP & SCALABILITY
    # ==========================================
    s11 = prs.slides.add_slide(blank_layout)
    set_slide_background(s11)
    add_header(s11, 11, "Future Roadmap & Enterprise Scalability", "Next-Horizon Capabilities")

    phases = [
        ("Phase 1: Deep GNN Embeddings",
         "Evolve in-memory AccountRelationshipGraph into temporal Graph Neural Networks (GNNs) for multi-hop entity resolution.",
         COLOR_PRIMARY),
        ("Phase 2: Federated Learning",
         "Train fraud risk gradients across multi-bank consortiums using privacy-preserving federated averaging without sharing PII.",
         COLOR_ACCENT),
        ("Phase 3: ISO 20022 & Auto-Filing",
         "Extend FinCEN SAR Form 111 generator with automated BSA E-Filing XML submission and ISO 20022 real-time wire parsing.",
         COLOR_WARNING),
        ("Phase 4: Kafka + Flink Mesh",
         "Distribute the LinkedBlockingQueue ingestion layer onto partitioned Apache Kafka + Flink clusters for multi-region HA.",
         COLOR_SUCCESS)
    ]

    for idx, (ph_title, ph_desc, ph_col) in enumerate(phases):
        x = Inches(0.8 + idx * 2.98)
        card = s11.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, x, Inches(1.5), Inches(2.8), Inches(5.3))
        card.fill.solid()
        card.fill.fore_color.rgb = COLOR_CARD
        card.line.color.rgb = ph_col
        card.line.width = Pt(1.5)

        badge = s11.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, x + Inches(0.18), Inches(1.72), Inches(1.1), Inches(0.32))
        badge.fill.solid()
        badge.fill.fore_color.rgb = COLOR_CODE_BG
        badge.line.color.rgb = ph_col
        badge.line.width = Pt(1.0)
        btf = badge.text_frame
        btf.margin_left = btf.margin_top = btf.margin_right = btf.margin_bottom = 0
        bp = btf.paragraphs[0]
        bp.alignment = PP_ALIGN.CENTER
        bp.text = f"HORIZON {idx + 1}"
        bp.font.size = Pt(9.5)
        bp.font.bold = True
        bp.font.color.rgb = ph_col

        tb = s11.shapes.add_textbox(x + Inches(0.18), Inches(2.22), Inches(2.44), Inches(4.3))
        tf = tb.text_frame
        tf.word_wrap = True
        tf.margin_left = tf.margin_top = tf.margin_right = tf.margin_bottom = 0

        p1 = tf.paragraphs[0]
        p1.text = ph_title
        p1.font.size = Pt(15)
        p1.font.bold = True
        p1.font.color.rgb = ph_col

        p2 = tf.add_paragraph()
        p2.text = ph_desc
        p2.font.size = Pt(12)
        p2.font.color.rgb = COLOR_TEXT_MAIN
        p2.space_before = Pt(14)

    # ==========================================
    # SLIDE 12: CONCLUSION & Q&A
    # ==========================================
    s12 = prs.slides.add_slide(blank_layout)
    set_slide_background(s12)
    add_header(s12, 12, "Conclusion, Key Takeaways & Live System Access", "Summary & Q&A")

    add_card(s12, Inches(0.8), Inches(1.5), Inches(5.65), Inches(5.3),
             "Engineering Takeaways",
             [
                 "Pure Industrial Java: Zero ORM bloat—custom JDBC pool, PreparedStatements, and ACID rollback guarantees.",
                 "Explainable Hybrid AI: Z-score outliers, Haversine travel velocity, Luhn/BIN validation, and Mule Graph topology.",
                 "Concurrent Resilience: Producer-Consumer ThreadPool + PriorityBlockingQueue + Atomic telemetry.",
                 "Audit & Regulatory Ready: Append-only audit logs, RFC 4180 CSV feeds, and FinCEN SAR Form 111 dossiers."
             ], border_color=COLOR_PRIMARY, title_color=COLOR_PRIMARY, body_font_size=12)

    add_card(s12, Inches(6.88), Inches(1.5), Inches(5.65), Inches(5.3),
             "Live Demo Endpoints & Credentials",
             [
                 "Login Portal: http://localhost:8080/login",
                 "Admin Console: /admin/dashboard (admin / admin123)",
                 "User Portal: /user/dashboard (john_doe / password123)",
                 "REST APIs: POST /api/v1/evaluate  •  POST /api/v1/simulate  •  GET /api/v1/metrics",
                 "Compliance: GET /export/sar?transactionId=...  •  /export/transactions  •  /export/audit",
                 "Thank You! Open for Technical Architecture Review & Live Walkthrough."
             ], border_color=COLOR_SUCCESS, title_color=COLOR_SUCCESS, body_font_size=11.5)

    output_file = "FraudShield_Executive_Presentation.pptx"
    prs.save(output_file)
    print(f"Executive presentation saved successfully to: {output_file}")

    prs.save("Fraud_Detection_System_Presentation.pptx")
    print("Updated Fraud_Detection_System_Presentation.pptx")


if __name__ == "__main__":
    create_deck()
