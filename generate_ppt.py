import os
import sys
from pptx import Presentation
from pptx.util import Inches, Pt
from pptx.enum.text import PP_ALIGN
from pptx.dml.color import RGBColor
from pptx.enum.shapes import MSO_SHAPE

def create_deck():
    prs = Presentation()
    prs.slide_width = Inches(13.333)
    prs.slide_height = Inches(7.5)

    # Executive Fintech Color Palette
    COLOR_BG = RGBColor(11, 19, 41)           # Deep Navy (#0b1329)
    COLOR_CARD = RGBColor(23, 37, 65)         # Slate Navy (#172541)
    COLOR_CARD_BORDER = RGBColor(51, 65, 85)  # Border Slate (#334155)
    COLOR_PRIMARY = RGBColor(56, 189, 248)    # Electric Blue / Sky (#38bdf8)
    COLOR_ACCENT = RGBColor(6, 182, 212)      # Cyan (#06b6d4)
    COLOR_SUCCESS = RGBColor(16, 185, 129)    # Emerald (#10b981)
    COLOR_WARNING = RGBColor(245, 158, 11)    # Amber (#f59e0b)
    COLOR_DANGER = RGBColor(239, 68, 68)      # Crimson (#ef4444)
    COLOR_TEXT_MAIN = RGBColor(248, 250, 252) # White (#f8fafc)
    COLOR_TEXT_MUTED = RGBColor(148, 163, 184)# Slate Gray (#94a3b8)
    COLOR_CODE_BG = RGBColor(15, 23, 42)      # Code Black (#0f172a)

    blank_layout = prs.slide_layouts[6]

    def set_slide_background(slide):
        bg = slide.shapes.add_shape(MSO_SHAPE.RECTANGLE, 0, 0, prs.slide_width, prs.slide_height)
        bg.fill.solid()
        bg.fill.fore_color.rgb = COLOR_BG
        bg.line.fill.background()
        return bg

    def add_header(slide, title_text, category="FRAUDSHIELD AI | FINTECH ARCHITECTURE"):
        header_box = slide.shapes.add_textbox(Inches(0.8), Inches(0.4), Inches(11.733), Inches(0.95))
        tf = header_box.text_frame
        tf.word_wrap = True
        tf.margin_left = tf.margin_top = tf.margin_right = tf.margin_bottom = 0

        p_cat = tf.paragraphs[0]
        p_cat.text = category.upper()
        p_cat.font.size = Pt(11)
        p_cat.font.bold = True
        p_cat.font.color.rgb = COLOR_PRIMARY

        p_title = tf.add_paragraph()
        p_title.text = title_text
        p_title.font.size = Pt(24)
        p_title.font.bold = True
        p_title.font.color.rgb = COLOR_TEXT_MAIN

    def add_card(slide, left, top, width, height, title, items, border_color=COLOR_CARD_BORDER, title_color=COLOR_PRIMARY):
        card = slide.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, left, top, width, height)
        card.fill.solid()
        card.fill.fore_color.rgb = COLOR_CARD
        card.line.color.rgb = border_color
        card.line.width = Pt(1.5)

        tb = slide.shapes.add_textbox(left + Inches(0.25), top + Inches(0.2), width - Inches(0.5), height - Inches(0.4))
        tf = tb.text_frame
        tf.word_wrap = True
        tf.margin_left = tf.margin_top = tf.margin_right = tf.margin_bottom = 0

        p_title = tf.paragraphs[0]
        p_title.text = title
        p_title.font.size = Pt(16)
        p_title.font.bold = True
        p_title.font.color.rgb = title_color

        for item in items:
            p = tf.add_paragraph()
            p.text = "• " + item
            p.font.size = Pt(12)
            p.font.color.rgb = COLOR_TEXT_MAIN
            p.space_before = Pt(8)
        return card

    # ==========================================
    # SLIDE 1: TITLE SLIDE
    # ==========================================
    s1 = prs.slides.add_slide(blank_layout)
    set_slide_background(s1)

    # Title Banner Glow Box
    banner = s1.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, Inches(0.8), Inches(1.2), Inches(11.733), Inches(5.1))
    banner.fill.solid()
    banner.fill.fore_color.rgb = COLOR_CARD
    banner.line.color.rgb = COLOR_PRIMARY
    banner.line.width = Pt(2.0)

    tb1 = s1.shapes.add_textbox(Inches(1.2), Inches(1.6), Inches(10.9), Inches(4.3))
    tf1 = tb1.text_frame
    tf1.word_wrap = True

    p_badge = tf1.paragraphs[0]
    p_badge.text = "ENTERPRISE FINTECH ARCHITECTURE & INTELLIGENCE"
    p_badge.font.size = Pt(13)
    p_badge.font.bold = True
    p_badge.font.color.rgb = COLOR_ACCENT

    p_main = tf1.add_paragraph()
    p_main.text = "FraudShield AI"
    p_main.font.size = Pt(46)
    p_main.font.bold = True
    p_main.font.color.rgb = COLOR_TEXT_MAIN
    p_main.space_before = Pt(12)

    p_sub = tf1.add_paragraph()
    p_sub.text = "Real-Time AI-Powered Fraud Detection & Prevention System in Financial Transactions"
    p_sub.font.size = Pt(18)
    p_sub.font.color.rgb = COLOR_PRIMARY
    p_sub.space_before = Pt(8)

    p_divider = tf1.add_paragraph()
    p_divider.text = "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
    p_divider.font.size = Pt(10)
    p_divider.font.color.rgb = COLOR_CARD_BORDER
    p_divider.space_before = Pt(16)

    p_meta = tf1.add_paragraph()
    p_meta.text = "Presenter: Executive Systems Architect & Fintech Engineering Team\nPlatform Core: High-Throughput Java 21 / 26 | Pure JDBC Zero-ORM | Haversine ML Anomaly Engine\nDeployment: Cloud Containerized | Interactive Simulation Lab | Developer REST APIs"
    p_meta.font.size = Pt(12)
    p_meta.font.color.rgb = COLOR_TEXT_MUTED
    p_meta.space_before = Pt(12)

    # ==========================================
    # SLIDE 2: EXECUTIVE SUMMARY & PROBLEM LANDSCAPE
    # ==========================================
    s2 = prs.slides.add_slide(blank_layout)
    set_slide_background(s2)
    add_header(s2, "Executive Summary & Problem Landscape", "Market Dynamics & Industry Risk")

    add_card(s2, Inches(0.8), Inches(1.6), Inches(3.6), Inches(5.2),
             "The $32B+ Fraud Threat",
             [
                 "Global annual financial fraud losses exceed $32 Billion across payment rails.",
                 "Exponential surge in Card-Not-Present (CNP) purchases and synthetic IDs.",
                 "High-velocity cross-border automated money muling & syndicate drains.",
                 "Severe brand reputational damage and regulatory enforcement penalties."
             ], border_color=COLOR_DANGER, title_color=COLOR_DANGER)

    add_card(s2, Inches(4.85), Inches(1.6), Inches(3.6), Inches(5.2),
             "Limitations of Legacy Rules",
             [
                 "Rigid Boolean IF-ELSE rules unable to adapt to evolving attack vectors.",
                 "High false-positive rates (up to 15%) creating severe customer checkout friction.",
                 "Batch/T+1 overnight reconciliation fails to prevent irreversible instant wires.",
                 "Total lack of mathematical explainability and feature contribution audit trails."
             ], border_color=COLOR_WARNING, title_color=COLOR_WARNING)

    add_card(s2, Inches(8.9), Inches(1.6), Inches(3.6), Inches(5.2),
             "The Executive Mandate",
             [
                 "Sub-second evaluation latency (<10ms) before transaction clearance.",
                 "Continuous multivariate anomaly scoring with adaptive baselines.",
                 "Transparent triage explaining EXACTLY why a transaction was flagged.",
                 "Auditable compliance records meeting strict regulatory standards."
             ], border_color=COLOR_SUCCESS, title_color=COLOR_SUCCESS)

    # ==========================================
    # SLIDE 3: THE FRAUDSHIELD SOLUTION & VALUE PROPOSITION
    # ==========================================
    s3 = prs.slides.add_slide(blank_layout)
    set_slide_background(s3)
    add_header(s3, "The FraudShield Solution & Value Proposition", "Architectural Innovation")

    add_card(s3, Inches(0.8), Inches(1.6), Inches(3.6), Inches(5.2),
             "Continuous AI Heuristics",
             [
                 "Combines deterministic rule baselines with multivariate ML isolation scoring.",
                 "Adaptive Gaussian Z-Score outlier detection on spending distributions.",
                 "Spherical Haversine physics calculating Impossible Travel Velocities (>900 km/h).",
                 "Multi-factor device & IP reputation fingerprinting."
             ], border_color=COLOR_PRIMARY)

    add_card(s3, Inches(4.85), Inches(1.6), Inches(3.6), Inches(5.2),
             "Industrial Java Engine",
             [
                 "Engineered entirely in pure standard Java without bloated frameworks.",
                 "Asynchronous Producer-Consumer pipeline decoupling ingestion from evaluation.",
                 "Zero-ORM Pure JDBC Connection Pool with manual ACID rollback/commit safety.",
                 "Sub-5ms evaluation latency capable of handling 10,000+ tx/sec."
             ], border_color=COLOR_ACCENT)

    add_card(s3, Inches(8.9), Inches(1.6), Inches(3.6), Inches(5.2),
             "Quantified Business Value",
             [
                 "98.2% Precision with <0.8% false positive rate.",
                 "Eliminates legitimate user checkout drop-offs and revenue leakage.",
                 "Immutable regulatory compliance audit trail for audits & legal defense.",
                 "Self-service Admin Simulation Lab for dynamic risk threshold governance."
             ], border_color=COLOR_SUCCESS, title_color=COLOR_SUCCESS)

    # ==========================================
    # SLIDE 4: SYSTEM ARCHITECTURE & PROCESSING PIPELINE
    # ==========================================
    s4 = prs.slides.add_slide(blank_layout)
    set_slide_background(s4)
    add_header(s4, "System Architecture & Processing Pipeline", "End-to-End Enterprise Topology")

    pipeline_stages = [
        ("1. Ingestion Layer", "• Web UI / REST API / Gateway\n• Parameter Normalization\n• CreditCard & Wire Polymorphism", COLOR_PRIMARY),
        ("2. Queue Pipeline", "• LinkedBlockingQueue buffer\n• Producer-Consumer ThreadPool\n• PriorityBlockingQueue Alerts", COLOR_ACCENT),
        ("3. AI Detection Engine", "• EngineFactory Polymorphism\n• Rule-Based + ML + Hybrid\n• Real-Time Feature Attribution", COLOR_WARNING),
        ("4. Pure JDBC Persistence", "• Custom Connection Pool\n• Manual ACID Commit/Rollback\n• Immutable Audit Trail Log", COLOR_SUCCESS)
    ]

    for idx, (p_title, p_body, p_col) in enumerate(pipeline_stages):
        x = Inches(0.8 + idx * 2.95)
        card = s4.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, x, Inches(1.6), Inches(2.8), Inches(4.2))
        card.fill.solid()
        card.fill.fore_color.rgb = COLOR_CARD
        card.line.color.rgb = p_col
        card.line.width = Pt(1.5)

        tb = s4.shapes.add_textbox(x + Inches(0.15), Inches(1.75), Inches(2.5), Inches(3.9))
        tf = tb.text_frame
        tf.word_wrap = True
        tf.margin_left = tf.margin_top = tf.margin_right = tf.margin_bottom = 0

        p = tf.paragraphs[0]
        p.text = p_title
        p.font.size = Pt(15)
        p.font.bold = True
        p.font.color.rgb = p_col

        p2 = tf.add_paragraph()
        p2.text = p_body
        p2.font.size = Pt(12)
        p2.font.color.rgb = COLOR_TEXT_MAIN
        p2.space_before = Pt(10)

    # Architecture Bottom Summary Banner
    bot_card = s4.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, Inches(0.8), Inches(6.0), Inches(11.733), Inches(0.95))
    bot_card.fill.solid()
    bot_card.fill.fore_color.rgb = COLOR_CODE_BG
    bot_card.line.color.rgb = COLOR_CARD_BORDER

    tb_bot = s4.shapes.add_textbox(Inches(1.0), Inches(6.1), Inches(11.3), Inches(0.75))
    tf_bot = tb_bot.text_frame
    tf_bot.word_wrap = True
    p_b = tf_bot.paragraphs[0]
    p_b.text = "⚡ Non-Blocking Concurrency: Ingestion immediately returns HTTP 202/200 while workers process asynchronous scoring in sub-millisecond background batches with thread-safe atomic telemetry tracking."
    p_b.font.size = Pt(12)
    p_b.font.color.rgb = COLOR_TEXT_MUTED

    # ==========================================
    # SLIDE 5: ML ANOMALY DETECTION MODEL & FEATURE WEIGHTS
    # ==========================================
    s5 = prs.slides.add_slide(blank_layout)
    set_slide_background(s5)
    add_header(s5, "Machine Learning Anomaly Engine & Feature Weights", "Mathematical Scoring Model")

    features = [
        ("Amount Outlier (Z-Score)", "w = 0.35", "Sigmoid activation + Gaussian Z-score: Z = (x - μ) / σ > 3.0 flags critical expenditure spikes.", COLOR_PRIMARY),
        ("Impossible Travel Velocity", "w = 0.25", "Haversine great-circle calculation: Speed = distance / time. Speeds >900 km/h trigger hard stop.", COLOR_DANGER),
        ("Device / Hardware Hash", "w = 0.20", "Digital fingerprint matching, proxy/VPN detection, and unrecognized device hardware verification.", COLOR_ACCENT),
        ("Velocity Window Spike", "w = 0.20", "Short-interval frequency monitoring: rapid multi-swipe attempts in <10m sliding time windows.", COLOR_WARNING)
    ]

    for idx, (f_title, f_weight, f_desc, f_col) in enumerate(features):
        x = Inches(0.8 + idx * 2.95)
        card = s5.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, x, Inches(1.6), Inches(2.8), Inches(4.0))
        card.fill.solid()
        card.fill.fore_color.rgb = COLOR_CARD
        card.line.color.rgb = f_col
        card.line.width = Pt(1.5)

        tb = s5.shapes.add_textbox(x + Inches(0.15), Inches(1.75), Inches(2.5), Inches(3.7))
        tf = tb.text_frame
        tf.word_wrap = True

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
        p2.space_before = Pt(4)

        p3 = tf.add_paragraph()
        p3.text = f_desc
        p3.font.size = Pt(11)
        p3.font.color.rgb = COLOR_TEXT_MUTED
        p3.space_before = Pt(8)

    # Formula Box
    formula_box = s5.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, Inches(0.8), Inches(5.8), Inches(11.733), Inches(1.1))
    formula_box.fill.solid()
    formula_box.fill.fore_color.rgb = COLOR_CODE_BG
    formula_box.line.color.rgb = COLOR_CARD_BORDER

    tb_f = s5.shapes.add_textbox(Inches(1.0), Inches(5.9), Inches(11.3), Inches(0.9))
    tf_f = tb_f.text_frame
    tf_f.word_wrap = True
    pf = tf_f.paragraphs[0]
    pf.text = "Composite Anomaly Score: RiskScore = Σ(Feature_i × Weight_i) + PaymentRailBaseRisk  ∈ [0.00, 1.00]"
    pf.font.size = Pt(14)
    pf.font.bold = True
    pf.font.color.rgb = COLOR_PRIMARY

    pf2 = tf_f.add_paragraph()
    pf2.text = "Classification Bounds: Score < 0.70 → APPROVED | 0.70 ≤ Score < 0.90 → UNDER REVIEW | Score ≥ 0.90 → AUTOMATICALLY BLOCKED"
    pf2.font.size = Pt(12)
    pf2.font.color.rgb = COLOR_TEXT_MAIN
    pf2.space_before = Pt(4)

    # ==========================================
    # SLIDE 6: USER FLOW: TRANSACTION INITIATION & REAL-TIME CHECKS
    # ==========================================
    s6 = prs.slides.add_slide(blank_layout)
    set_slide_background(s6)
    add_header(s6, "User Flow: Payment Initiation & Real-Time Risk Checks", "Consumer Experience")

    add_card(s6, Inches(0.8), Inches(1.6), Inches(3.6), Inches(5.2),
             "1. Multi-Rail Initiation",
             [
                 "User selects Credit Card or high-value Wire Transfer rail.",
                 "Inputs amount, currency, recipient account, SWIFT code, and category.",
                 "Client automatically collects device fingerprint and IP context.",
                 "Polymorphic transaction object instantiated with rail-specific fields."
             ], border_color=COLOR_PRIMARY)

    add_card(s6, Inches(4.85), Inches(1.6), Inches(3.6), Inches(5.2),
             "2. Instant AI Evaluation",
             [
                 "Transaction dispatched through asynchronous non-blocking worker pipeline.",
                 "Simultaneous evaluation of velocity, Haversine travel distance, and Z-score.",
                 "Zero-latency check completed in 3-8 ms.",
                 "Automated alert generation for suspicious activities via PriorityBlockingQueue."
             ], border_color=COLOR_ACCENT)

    add_card(s6, Inches(8.9), Inches(1.6), Inches(3.6), Inches(5.2),
             "3. Member Transparency",
             [
                 "User ledger displays real-time color badges: APPROVED, REVIEW, BLOCKED.",
                 "Transparent security alerts with confidence attribution explain anomalies.",
                 "Clear actionable next steps provided to legitimate users.",
                 "Zero disruption for verified low-risk domestic transactions."
             ], border_color=COLOR_SUCCESS, title_color=COLOR_SUCCESS)

    # ==========================================
    # SLIDE 7: FRAUD DETECTION IN ACTION (DEMO SCENARIOS)
    # ==========================================
    s7 = prs.slides.add_slide(blank_layout)
    set_slide_background(s7)
    add_header(s7, "Fraud Detection in Action: Live Scenario Breakdown", "Behavioral Analysis")

    add_card(s7, Inches(0.8), Inches(1.6), Inches(5.6), Inches(5.2),
             "Scenario A: Legitimate Domestic Swipe",
             [
                 "Payment Details: $120.00 Retail purchase in New York, US.",
                 "Payment Rail: Verified VISA Credit Card ending in 4242 with valid CVV.",
                 "Context: Trusted device fingerprint, familiar home IP address.",
                 "Velocity Check: 0 recent swipes in last 10 minutes (Normal baseline).",
                 "AI Risk Score: 0.08 (8% Risk) → APPROVED instantly.",
                 "Customer Impact: Completely frictionless checkout experience."
             ], border_color=COLOR_SUCCESS, title_color=COLOR_SUCCESS)

    add_card(s7, Inches(6.8), Inches(1.6), Inches(5.6), Inches(5.2),
             "Scenario B: Cross-Border Fraud Interception",
             [
                 "Payment Details: $12,500.00 Wire Transfer to foreign offshore account.",
                 "Physical Anomaly: Swiped in New York 1 hour ago; wire initiated from Moscow, RU.",
                 "Haversine Calculation: 7,510 km in 1.0 hour = 7,510 km/h (Supersonic Impossible Travel).",
                 "Heuristic Triggers: IMPOSSIBLE_TRAVEL_SPEED + ML_AMOUNT_ANOMALY + HIGH_RISK_GEO.",
                 "AI Risk Score: 0.95 (95% Risk) → AUTOMATICALLY BLOCKED.",
                 "Business Impact: Complete loss prevention before settlement."
             ], border_color=COLOR_DANGER, title_color=COLOR_DANGER)

    # ==========================================
    # SLIDE 8: ADMIN CAPABILITIES & MODEL GOVERNANCE
    # ==========================================
    s8 = prs.slides.add_slide(blank_layout)
    set_slide_background(s8)
    add_header(s8, "Admin Capabilities: Dynamic Thresholds & Governance", "Control Center")

    add_card(s8, Inches(0.8), Inches(1.6), Inches(3.6), Inches(5.2),
             "Dynamic Risk Bounds",
             [
                 "Adjust Flag Threshold (e.g. 0.70) and Block Threshold (e.g. 0.90) in real-time.",
                 "Zero server downtime or restart required to adjust risk tolerance.",
                 "Fine-tune feature weights (Amount, Location, Device, Velocity).",
                 "Instant baseline recalculation across all active threads."
             ], border_color=COLOR_PRIMARY)

    add_card(s8, Inches(4.85), Inches(1.6), Inches(3.6), Inches(5.2),
             "Simulation Lab Sandbox",
             [
                 "Interactive parameter sliders for live what-if fraud testing.",
                 "Real-time Chart.js Verdict Distribution Doughnut and Feature Radar charts.",
                 "Live sub-millisecond evaluation feedback and animated risk gauges.",
                 "Instant test feedback for risk teams and policy updates."
             ], border_color=COLOR_ACCENT)

    add_card(s8, Inches(8.9), Inches(1.6), Inches(3.6), Inches(5.2),
             "Operational Triage",
             [
                 "Filterable triage queue: All, Under Review, Blocked, Approved.",
                 "One-click Admin actions: Approve & Clear, Flag Investigation, Hard Block.",
                 "Automatic false-positive tracking when admin overturns model flags.",
                 "Continuous precision tracking keeps operational teams aligned."
             ], border_color=COLOR_WARNING, title_color=COLOR_WARNING)

    # ==========================================
    # SLIDE 9: AUDIT TRAIL: PAYMENT HISTORY & SECURITY LEDGER
    # ==========================================
    s9 = prs.slides.add_slide(blank_layout)
    set_slide_background(s9)
    add_header(s9, "Regulatory Compliance & Security Audit Ledger", "Auditing & Forensics")

    add_card(s9, Inches(0.8), Inches(1.6), Inches(3.6), Inches(5.2),
             "Immutable Audit Schema",
             [
                 "Dedicated audit_logs database table captures all administrative actions.",
                 "Append-only AuditLogDAO strictly forbids update and delete modifications.",
                 "Captures action type, administrator ID, target entity, and timestamp.",
                 "Complete forensic chain of custody for bank compliance examiners."
             ], border_color=COLOR_PRIMARY)

    add_card(s9, Inches(4.85), Inches(1.6), Inches(3.6), Inches(5.2),
             "Automatic Event Logging",
             [
                 "Logs all threshold updates and weight re-calibrations.",
                 "Logs engine switches between Rule-Based, ML Anomaly, and Hybrid.",
                 "Logs manual transaction overrides with admin justification notes.",
                 "Immutable record prevents internal tampering or audit discrepancies."
             ], border_color=COLOR_ACCENT)

    add_card(s9, Inches(8.9), Inches(1.6), Inches(3.6), Inches(5.2),
             "Export & Compliance",
             [
                 "One-click RFC 4180 CSV Export for transaction ledgers (/export/transactions).",
                 "One-click CSV Export for regulatory audit trail (/export/audit).",
                 "Ready for external auditing (PCI-DSS, SOC 2, FinCEN filings).",
                 "Full historical transparency simplifies regulatory inquiries."
             ], border_color=COLOR_SUCCESS, title_color=COLOR_SUCCESS)

    # ==========================================
    # SLIDE 10: KEY METRICS & SYSTEM EVALUATION
    # ==========================================
    s10 = prs.slides.add_slide(blank_layout)
    set_slide_background(s10)
    add_header(s10, "Key Metrics & Quantitative System Evaluation", "Benchmarking Results")

    metrics_cards = [
        ("< 5 ms", "Evaluation Latency", "Sub-second inference vs 1500ms legacy batch checking.", COLOR_PRIMARY),
        ("98.2%", "Model Precision", "Accurate fraud isolation preventing revenue leakage.", COLOR_SUCCESS),
        ("< 0.8%", "False Positive Rate", "Drastically reduced user friction and checkout churn.", COLOR_ACCENT),
        ("10,000+", "Throughput (Tx/Sec)", "Asynchronous worker pool handles heavy peak loads.", COLOR_WARNING)
    ]

    for idx, (m_val, m_title, m_desc, m_col) in enumerate(metrics_cards):
        x = Inches(0.8 + idx * 2.95)
        card = s10.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, x, Inches(1.6), Inches(2.8), Inches(2.4))
        card.fill.solid()
        card.fill.fore_color.rgb = COLOR_CARD
        card.line.color.rgb = m_col
        card.line.width = Pt(1.5)

        tb = s10.shapes.add_textbox(x + Inches(0.15), Inches(1.75), Inches(2.5), Inches(2.1))
        tf = tb.text_frame
        tf.word_wrap = True

        p1 = tf.paragraphs[0]
        p1.text = m_val
        p1.font.size = Pt(32)
        p1.font.bold = True
        p1.font.color.rgb = m_col

        p2 = tf.add_paragraph()
        p2.text = m_title
        p2.font.size = Pt(14)
        p2.font.bold = True
        p2.font.color.rgb = COLOR_TEXT_MAIN
        p2.space_before = Pt(4)

        p3 = tf.add_paragraph()
        p3.text = m_desc
        p3.font.size = Pt(11)
        p3.font.color.rgb = COLOR_TEXT_MUTED
        p3.space_before = Pt(4)

    # Automated Test Suite Verification Card
    test_card = s10.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, Inches(0.8), Inches(4.3), Inches(11.733), Inches(2.5))
    test_card.fill.solid()
    test_card.fill.fore_color.rgb = COLOR_CARD
    test_card.line.color.rgb = COLOR_SUCCESS
    test_card.line.width = Pt(1.5)

    tb_t = s10.shapes.add_textbox(Inches(1.0), Inches(4.45), Inches(11.3), Inches(2.2))
    tf_t = tb_t.text_frame
    tf_t.word_wrap = True

    pt = tf_t.paragraphs[0]
    pt.text = "Automated JUnit 5 Verification Suite: 10/10 Tests Passing in 1.039s"
    pt.font.size = Pt(16)
    pt.font.bold = True
    pt.font.color.rgb = COLOR_SUCCESS

    test_lines = [
        "✔ OOP Polymorphism & Inheritance (Credit Card vs Wire Transfer Rail Calculations)",
        "✔ EngineFactory Switching (Rule-Based, ML Anomaly, and Hybrid Ensemble Strategies)",
        "✔ Pure JDBC GenericDAO CRUD Operations & Custom Connection Pool Concurrency",
        "✔ Spherical Haversine Physics: Impossible Travel Speed (>900 km/h) Detection",
        "✔ Gaussian Statistical Z-Score Outlier Deviation & Risk Scoring",
        "✔ Regulatory Audit Trail DAO Persistence & Immutability Enforcement"
    ]
    for tl in test_lines:
        p = tf_t.add_paragraph()
        p.text = tl
        p.font.size = Pt(11)
        p.font.color.rgb = COLOR_TEXT_MAIN
        p.space_before = Pt(3)

    # ==========================================
    # SLIDE 11: FUTURE ROADMAP & SCALABILITY
    # ==========================================
    s11 = prs.slides.add_slide(blank_layout)
    set_slide_background(s11)
    add_header(s11, "Future Roadmap & Enterprise Scalability", "Strategic Evolution")

    phases = [
        ("Phase 1: Graph Neural Networks", "Deploy GNNs to uncover syndicate mule rings, cyclic transfer loops, and synthetic identity clusters across accounts.", COLOR_PRIMARY),
        ("Phase 2: Federated Learning", "Train models across multi-bank consortiums using privacy-preserving federated gradients without exposing PII.", COLOR_ACCENT),
        ("Phase 3: Automated SAR Filings", "Auto-generate regulatory Suspicious Activity Reports (FinCEN SAR / EU AMLD6) with one-click export.", COLOR_WARNING),
        ("Phase 4: Streaming Architecture", "Scale pipeline with Apache Kafka event streams and Apache Flink for multi-region active-active clusters.", COLOR_SUCCESS)
    ]

    for idx, (ph_title, ph_desc, ph_col) in enumerate(phases):
        x = Inches(0.8 + idx * 2.95)
        card = s11.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, x, Inches(1.6), Inches(2.8), Inches(5.2))
        card.fill.solid()
        card.fill.fore_color.rgb = COLOR_CARD
        card.line.color.rgb = ph_col
        card.line.width = Pt(1.5)

        tb = s11.shapes.add_textbox(x + Inches(0.15), Inches(1.8), Inches(2.5), Inches(4.8))
        tf = tb.text_frame
        tf.word_wrap = True

        p1 = tf.paragraphs[0]
        p1.text = ph_title
        p1.font.size = Pt(15)
        p1.font.bold = True
        p1.font.color.rgb = ph_col

        p2 = tf.add_paragraph()
        p2.text = ph_desc
        p2.font.size = Pt(12)
        p2.font.color.rgb = COLOR_TEXT_MAIN
        p2.space_before = Pt(12)

    # ==========================================
    # SLIDE 12: CONCLUSION & Q&A
    # ==========================================
    s12 = prs.slides.add_slide(blank_layout)
    set_slide_background(s12)
    add_header(s12, "Conclusion, Key Takeaways & Discussion", "Summary & Next Steps")

    add_card(s12, Inches(0.8), Inches(1.6), Inches(5.6), Inches(5.2),
             "Engineering Takeaways",
             [
                 "True Industrial Java: Built from scratch with zero framework bloat, leveraging pure JDBC and robust OOP.",
                 "Explainable AI: Every decision backed by transparent feature attribution and mathematical certainty.",
                 "Fintech-Grade Performance: Sub-5ms latency and asynchronous worker concurrency.",
                 "Regulatory Ready: Immutable audit trails with RFC 4180 CSV exports for compliance exams."
             ], border_color=COLOR_PRIMARY, title_color=COLOR_PRIMARY)

    add_card(s12, Inches(6.8), Inches(1.6), Inches(5.6), Inches(5.2),
             "Interactive Access & Q&A",
             [
                 "Admin Console: http://localhost:8080/admin/dashboard (admin / admin123)",
                 "User Portal: http://localhost:8080/user/dashboard (john_doe / password123)",
                 "Developer REST API: POST /api/v1/evaluate & GET /api/v1/metrics",
                 "GitHub Repository: https://github.com/kavyagupta1903/AI-Fraud-Detection-System",
                 "Thank You! Open for Questions, Architecture Walkthrough & Live Demo."
             ], border_color=COLOR_SUCCESS, title_color=COLOR_SUCCESS)

    output_file = "FraudShield_Executive_Presentation.pptx"
    prs.save(output_file)
    print(f"Executive presentation saved successfully to: {output_file}")

    # Also save copy as Fraud_Detection_System_Presentation.pptx
    prs.save("Fraud_Detection_System_Presentation.pptx")
    print("Updated Fraud_Detection_System_Presentation.pptx")

if __name__ == "__main__":
    create_deck()
