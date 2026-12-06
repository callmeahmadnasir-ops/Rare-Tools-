package com.raremind.tools.domain.tools.categories

import com.raremind.tools.domain.tools.ToolCategory
import com.raremind.tools.domain.tools.ToolExec
import com.raremind.tools.domain.tools.ToolField
import com.raremind.tools.domain.tools.ToolResultMetric
import com.raremind.tools.domain.tools.ToolResultOutput
import com.raremind.tools.domain.tools.UtilityToolDef
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.ceil

object BusinessJellyTools {
    private fun b(
        id: String,
        title: String,
        subtitle: String,
        kw: List<String>,
        fields: List<ToolField>,
        action: String = "Calculate",
        exec: (Map<String, String>) -> ToolResultOutput
    ) = UtilityToolDef(id, title, subtitle, ToolCategory.BUSINESS, kw, fields = fields, actionLabel = action, execute = exec)

    val all: List<UtilityToolDef> = listOf(
        // 1
        b("biz_invoice_maker", "Invoice & Subtotal Formatter", "Generate structured text/Markdown invoice with tax & total", listOf("invoice", "billing", "freelance"),
            listOf(
                ToolField.TextField("cli", "Client Name", "Acme Corp", "Acme Corp"),
                ToolField.TextField("items", "Item:Qty:Price (per line)", "UI Design:1:450\nAndroid Build:1:800", "UI Design:1:450\nAndroid Build:1:800", false, 3),
                ToolField.NumberField("tax", "Tax (%)", "10", "10")
            ), "Create Invoice") { m ->
            var sub = 0.0
            val rows = ToolExec.lines(ToolExec.str(m, "items")).mapNotNull { line ->
                val p = line.split(":")
                if (p.size >= 3) {
                    val qty = p[1].trim().toDoubleOrNull() ?: 1.0
                    val pr = p[2].trim().toDoubleOrNull() ?: 0.0
                    val tot = qty * pr
                    sub += tot
                    "${p[0].trim()} (x${ToolExec.fmt(qty, 0)}) = $${ToolExec.fmt(tot)}"
                } else null
            }
            val taxPct = ToolExec.num(m, "tax", 10.0)
            val taxAmt = sub * (taxPct / 100.0)
            val grand = sub + taxAmt
            val doc = "INVOICE — ${ToolExec.str(m, "cli")}\nDate: ${LocalDate.now()}\n--------------------\n${rows.joinToString("\n")}\n--------------------\nSubtotal: $${ToolExec.fmt(sub)}\nTax (${ToolExec.fmt(taxPct)}%): $${ToolExec.fmt(taxAmt)}\nTOTAL DUE: $${ToolExec.fmt(grand)}"
            ToolResultOutput("Total: $${ToolExec.fmt(grand)}", detailText = doc, copyText = doc)
        },
        // 2
        b("biz_receipt_maker", "Sales Receipt Generator", "Create clean payment confirmation receipt text", listOf("receipt", "payment", "pos"),
            listOf(
                ToolField.TextField("from", "Business Name", "Rare Studio", "Rare Studio"),
                ToolField.TextField("cust", "Customer", "Bilal Ahmed", "Bilal Ahmed"),
                ToolField.NumberField("amt", "Amount Paid ($)", "320", "320"),
                ToolField.ChoiceField("pay", "Method", listOf("Bank Transfer", "Card", "Cash", "PayPal"), 0)
            ), "Generate") { m ->
            val amt = ToolExec.fmt(ToolExec.num(m, "amt", 320.0))
            val doc = "PAYMENT RECEIPT\nFrom: ${ToolExec.str(m, "from")}\nReceived From: ${ToolExec.str(m, "cust")}\nAmount: $$amt\nMethod: ${ToolExec.str(m, "pay")}\nDate: ${LocalDate.now()}\nStatus: PAID"
            ToolResultOutput("Receipt $$amt", detailText = doc, copyText = doc)
        },
        // 3
        b("biz_quote_maker", "Client Project Quote Builder", "Format itemized project estimate & validity notice", listOf("quote", "estimate", "proposal"),
            listOf(
                ToolField.TextField("proj", "Project Title", "Mobile App Redesign", "Mobile App Redesign"),
                ToolField.NumberField("hrs", "Estimated Hours", "40", "40"),
                ToolField.NumberField("rate", "Hourly Rate ($)", "65", "65")
            ), "Build Quote") { m ->
            val hrs = ToolExec.num(m, "hrs", 40.0)
            val rate = ToolExec.num(m, "rate", 65.0)
            val tot = hrs * rate
            val doc = "PROJECT ESTIMATE\nProject: ${ToolExec.str(m, "proj")}\nEffort: ${ToolExec.fmt(hrs, 0)} hrs @ $${ToolExec.fmt(rate)}/hr\nTotal Estimate: $${ToolExec.fmt(tot)}\nValid for 30 days from ${LocalDate.now()}."
            ToolResultOutput("$${ToolExec.fmt(tot)} Quote", detailText = doc, copyText = doc)
        },
        // 4
        b("biz_expense_sum", "Expense Report Summarizer", "Sum categorized expense lines and compute total reimbursement", listOf("expense", "reimbursement", "accounting"),
            listOf(ToolField.TextField("exp", "Category:Amount lines", "Travel: 120\nHotel: 340\nMeals: 85\nSoftware: 49", "Travel: 120\nHotel: 340\nMeals: 85\nSoftware: 49", false, 4)), "Summarize") { m ->
            var sum = 0.0; var cnt = 0
            ToolExec.lines(ToolExec.str(m, "exp")).forEach { l ->
                val v = l.substringAfter(":").trim().toDoubleOrNull()
                if (v != null) { sum += v; cnt++ }
            }
            ToolResultOutput("Total: $${ToolExec.fmt(sum)}", metrics = listOf(ToolResultMetric("Line Items", "$cnt")))
        },
        // 5
        b("biz_profit_margin", "Gross Profit Margin & Markup Calc", "Calculate gross profit, margin % and markup % from cost & price", listOf("margin", "markup", "profit", "pricing"),
            listOf(
                ToolField.NumberField("cost", "Unit Cost ($)", "40", "40"),
                ToolField.NumberField("sell", "Selling Price ($)", "100", "100")
            )) { m ->
            val cost = ToolExec.num(m, "cost", 40.0).coerceAtLeast(0.01)
            val sell = ToolExec.num(m, "sell", 100.0).coerceAtLeast(0.01)
            val profit = sell - cost
            val margin = (profit / sell) * 100.0
            val markup = (profit / cost) * 100.0
            ToolResultOutput("${ToolExec.fmt(margin, 1)}% Margin", metrics = listOf(ToolResultMetric("Markup", "${ToolExec.fmt(markup, 1)}%"), ToolResultMetric("Profit", "$${ToolExec.fmt(profit)}")))
        },
        // 6
        b("biz_markup_to_margin", "Selling Price from Cost + Desired Margin", "Compute exact selling price to achieve target profit margin %", listOf("pricing", "margin", "retail"),
            listOf(
                ToolField.NumberField("cost", "Cost ($)", "60", "60"),
                ToolField.NumberField("m", "Target Margin (%)", "40", "40")
            )) { m ->
            val cost = ToolExec.num(m, "cost", 60.0)
            val margin = (ToolExec.num(m, "m", 40.0) / 100.0).coerceIn(0.0, 0.99)
            val price = cost / (1.0 - margin)
            ToolResultOutput("Sell Price: $${ToolExec.fmt(price)}", metrics = listOf(ToolResultMetric("Profit/Unit", "$${ToolExec.fmt(price - cost)}")))
        },
        // 7
        b("biz_break_even", "Break-Even Point Calculator", "Find units and revenue needed to cover fixed + variable costs", listOf("breakeven", "units", "startup"),
            listOf(
                ToolField.NumberField("fix", "Monthly Fixed Costs ($)", "5000", "5000"),
                ToolField.NumberField("pr", "Price per Unit ($)", "50", "50"),
                ToolField.NumberField("vc", "Variable Cost / Unit ($)", "18", "18")
            )) { m ->
            val contrib = (ToolExec.num(m, "pr", 50.0) - ToolExec.num(m, "vc", 18.0)).coerceAtLeast(0.01)
            val units = ceil(ToolExec.num(m, "fix", 5000.0) / contrib).toLong()
            ToolResultOutput("$units units to break even", metrics = listOf(ToolResultMetric("Break-Even Rev", "$${ToolExec.fmt(units * ToolExec.num(m, "pr", 50.0))}")))
        },
        // 8
        b("biz_roi_calc", "ROI (Return on Investment) Calc", "Calculate Net Profit and ROI % from invested vs returned capital", listOf("roi", "investment", "return"),
            listOf(
                ToolField.NumberField("inv", "Amount Invested ($)", "2500", "2500"),
                ToolField.NumberField("ret", "Final Value ($)", "3900", "3900")
            )) { m ->
            val inv = ToolExec.num(m, "inv", 2500.0).coerceAtLeast(0.01)
            val ret = ToolExec.num(m, "ret", 3900.0)
            val net = ret - inv
            val roi = (net / inv) * 100.0
            ToolResultOutput("ROI: ${ToolExec.fmt(roi, 1)}%", metrics = listOf(ToolResultMetric("Net Gain", "$${ToolExec.fmt(net)}")))
        },
        // 9
        b("biz_roas_calc", "Ad Campaign ROAS & CPA Calculator", "Measure Return on Ad Spend & Cost Per Acquisition", listOf("roas", "ads", "marketing", "cpa"),
            listOf(
                ToolField.NumberField("spend", "Ad Spend ($)", "1200", "1200"),
                ToolField.NumberField("rev", "Attributed Revenue ($)", "5400", "5400"),
                ToolField.NumberField("orders", "Total Orders", "90", "90", false)
            )) { m ->
            val sp = ToolExec.num(m, "spend", 1200.0).coerceAtLeast(0.01)
            val rev = ToolExec.num(m, "rev", 5400.0)
            val ord = ToolExec.num(m, "orders", 90.0).coerceAtLeast(1.0)
            ToolResultOutput("${ToolExec.fmt(rev / sp, 2)}x ROAS", metrics = listOf(ToolResultMetric("CPA", "$${ToolExec.fmt(sp / ord)}"), ToolResultMetric("AOV", "$${ToolExec.fmt(rev / ord)}")))
        },
        // 10
        b("biz_cac_ltv", "SaaS LTV, CAC & LTV:CAC Ratio", "Evaluate customer lifetime value against acquisition cost", listOf("saas", "ltv", "cac", "churn"),
            listOf(
                ToolField.NumberField("arpu", "Monthly ARPU ($)", "29", "29"),
                ToolField.NumberField("gm", "Gross Margin (%)", "80", "80"),
                ToolField.NumberField("churn", "Monthly Churn (%)", "4", "4"),
                ToolField.NumberField("cac", "CAC ($)", "140", "140")
            )) { m ->
            val arpu = ToolExec.num(m, "arpu", 29.0)
            val gm = ToolExec.num(m, "gm", 80.0) / 100.0
            val churn = (ToolExec.num(m, "churn", 4.0) / 100.0).coerceAtLeast(0.001)
            val cac = ToolExec.num(m, "cac", 140.0).coerceAtLeast(0.01)
            val ltv = (arpu * gm) / churn
            val ratio = ltv / cac
            ToolResultOutput("LTV: $${ToolExec.fmt(ltv)} (${ToolExec.fmt(ratio, 1)}x)", metrics = listOf(ToolResultMetric("Payback", "${ToolExec.fmt(cac / (arpu * gm).coerceAtLeast(0.1), 1)} mo")))
        },
        // 11
        b("biz_runway", "Startup Cash Burn & Runway Calc", "Compute net burn rate and months of runway remaining", listOf("burn", "runway", "startup", "cash"),
            listOf(
                ToolField.NumberField("cash", "Cash Balance ($)", "180000", "180000"),
                ToolField.NumberField("rev", "Monthly Revenue ($)", "12000", "12000"),
                ToolField.NumberField("exp", "Monthly Expenses ($)", "27000", "27000")
            )) { m ->
            val burn = ToolExec.num(m, "exp", 27000.0) - ToolExec.num(m, "rev", 12000.0)
            val cash = ToolExec.num(m, "cash", 180000.0)
            val msg = if (burn <= 0) "Cashflow Positive!" else "${ToolExec.fmt(cash / burn, 1)} months runway"
            ToolResultOutput(msg, metrics = listOf(ToolResultMetric("Net Burn/mo", "$${ToolExec.fmt(burn)}")))
        },
        // 12
        b("biz_freelance_rate", "Freelance Target Hourly Rate Calc", "Derive minimum hourly rate from income goal, overhead & billable hrs", listOf("freelance", "hourly", "rate", "salary"),
            listOf(
                ToolField.NumberField("goal", "Annual Net Goal ($)", "80000", "80000"),
                ToolField.NumberField("oh", "Annual Expenses/Tax ($)", "24000", "24000"),
                ToolField.NumberField("hrs", "Billable Hours / Week", "28", "28"),
                ToolField.NumberField("wks", "Working Weeks / Year", "48", "48", false)
            )) { m ->
            val totalNeed = ToolExec.num(m, "goal", 80000.0) + ToolExec.num(m, "oh", 24000.0)
            val billable = (ToolExec.num(m, "hrs", 28.0) * ToolExec.num(m, "wks", 48.0)).coerceAtLeast(1.0)
            val rate = totalNeed / billable
            ToolResultOutput("$${ToolExec.fmt(rate)} / hour", metrics = listOf(ToolResultMetric("Day Rate (8h)", "$${ToolExec.fmt(rate * 8)}")))
        },
        // 13
        b("biz_gst_vat", "GST / VAT Inclusive & Exclusive Calc", "Add VAT/GST or reverse-extract tax from gross total", listOf("gst", "vat", "tax", "invoice"),
            listOf(
                ToolField.NumberField("amt", "Amount", "1000", "1000"),
                ToolField.NumberField("rate", "Tax Rate (%)", "18", "18"),
                ToolField.ChoiceField("mode", "Mode", listOf("Add Tax (Excl -> Incl)", "Extract Tax (Incl -> Excl)"), 0)
            )) { m ->
            val amt = ToolExec.num(m, "amt", 1000.0)
            val r = ToolExec.num(m, "rate", 18.0) / 100.0
            if (ToolExec.str(m, "mode").startsWith("Extract")) {
                val net = amt / (1.0 + r)
                ToolResultOutput("Net: ${ToolExec.fmt(net)}", metrics = listOf(ToolResultMetric("Tax Included", ToolExec.fmt(amt - net))))
            } else {
                val gross = amt * (1.0 + r)
                ToolResultOutput("Total: ${ToolExec.fmt(gross)}", metrics = listOf(ToolResultMetric("Tax Added", ToolExec.fmt(gross - amt))))
            }
        },
        // 14
        b("biz_sales_comm", "Sales Commission & Bonus Estimator", "Calculate commission payout with optional accelerator bonus", listOf("commission", "sales", "bonus"),
            listOf(
                ToolField.NumberField("rev", "Closed Sales ($)", "45000", "45000"),
                ToolField.NumberField("pct", "Commission (%)", "8", "8"),
                ToolField.NumberField("base", "Base Retainer ($)", "2000", "2000")
            )) { m ->
            val comm = ToolExec.num(m, "rev", 45000.0) * (ToolExec.num(m, "pct", 8.0) / 100.0)
            val tot = ToolExec.num(m, "base", 2000.0) + comm
            ToolResultOutput("Total Pay: $${ToolExec.fmt(tot)}", metrics = listOf(ToolResultMetric("Commission", "$${ToolExec.fmt(comm)}")))
        },
        // 15
        b("biz_overtime_pay", "Payroll & Overtime Pay Calculator", "Compute regular + 1.5x overtime gross weekly pay", listOf("payroll", "overtime", "salary", "wages"),
            listOf(
                ToolField.NumberField("rate", "Hourly Rate ($)", "25", "25"),
                ToolField.NumberField("reg", "Regular Hours", "40", "40"),
                ToolField.NumberField("ot", "Overtime Hours (1.5x)", "6", "6")
            )) { m ->
            val r = ToolExec.num(m, "rate", 25.0)
            val reg = ToolExec.num(m, "reg", 40.0) * r
            val ot = ToolExec.num(m, "ot", 6.0) * r * 1.5
            ToolResultOutput("Gross: $${ToolExec.fmt(reg + ot)}", metrics = listOf(ToolResultMetric("Regular", "$${ToolExec.fmt(reg)}"), ToolResultMetric("Overtime", "$${ToolExec.fmt(ot)}")))
        },
        // 16
        b("biz_net_due_date", "Net-15 / 30 / 60 Invoice Due Date", "Find exact invoice due date from issue date & Net terms", listOf("net 30", "due date", "invoice"),
            listOf(
                ToolField.TextField("dt", "Issue Date (YYYY-MM-DD)", LocalDate.now().toString(), LocalDate.now().toString()),
                ToolField.ChoiceField("net", "Payment Terms", listOf("Net 7", "Net 15", "Net 30", "Net 45", "Net 60"), 2)
            )) { m ->
            val date = runCatching { LocalDate.parse(ToolExec.str(m, "dt").trim()) }.getOrElse { return@b ToolExec.err("Use YYYY-MM-DD date") }
            val days = ToolExec.str(m, "net", "Net 30").filter { it.isDigit() }.toLongOrNull() ?: 30L
            val due = date.plusDays(days)
            ToolResultOutput(due.format(DateTimeFormatter.ofPattern("MMM dd, yyyy")), metrics = listOf(ToolResultMetric("Term", "+$days days")))
        },
        // 17
        b("biz_currency_rate", "Custom Rate Currency Converter", "Convert any amount using your exact bank or FX rate", listOf("currency", "fx", "exchange", "usd"),
            listOf(
                ToolField.NumberField("amt", "Amount", "250", "250"),
                ToolField.NumberField("rate", "Exchange Rate", "278.5", "278.5"),
                ToolField.NumberField("fee", "Bank FX Fee (%)", "1.5", "1.5")
            )) { m ->
            val gross = ToolExec.num(m, "amt", 250.0) * ToolExec.num(m, "rate", 278.5)
            val net = gross * (1.0 - ToolExec.num(m, "fee", 1.5) / 100.0)
            ToolResultOutput(ToolExec.fmt(net, 2), metrics = listOf(ToolResultMetric("Mid-Market", ToolExec.fmt(gross, 2)), ToolResultMetric("Fee Cost", ToolExec.fmt(gross - net, 2))))
        },
        // 18
        b("biz_saas_audit", "Subscription Annual Cost Audit", "Sum monthly SaaS bills to expose true yearly & 5-year spend", listOf("subscriptions", "saas", "budget", "audit"),
            listOf(ToolField.TextField("subs", "Monthly Bills (one per line)", "15\n20\n12.99\n49\n9.99", "15\n20\n12.99\n49", false, 4))) { m ->
            val mo = ToolExec.numList(ToolExec.str(m, "subs")).sum()
            ToolResultOutput("$${ToolExec.fmt(mo * 12)} / year", metrics = listOf(ToolResultMetric("Monthly", "$${ToolExec.fmt(mo)}"), ToolResultMetric("5-Year", "$${ToolExec.fmt(mo * 60)}")))
        },
        // 19
        b("biz_meeting_cost", "Meeting Burn Cost Calculator", "Reveal the real payroll cost of team meetings", listOf("meeting", "cost", "productivity"),
            listOf(
                ToolField.NumberField("ppl", "Attendees", "6", "6", false),
                ToolField.NumberField("rate", "Avg Hourly Rate ($)", "55", "55"),
                ToolField.NumberField("min", "Duration (minutes)", "60", "60", false)
            )) { m ->
            val cost = ToolExec.num(m, "ppl", 6.0) * ToolExec.num(m, "rate", 55.0) * (ToolExec.num(m, "min", 60.0) / 60.0)
            ToolResultOutput("$${ToolExec.fmt(cost)} / meeting", metrics = listOf(ToolResultMetric("Weekly (1x/wk)", "$${ToolExec.fmt(cost * 52)}/yr")))
        },
        // 20
        b("biz_bulk_discount", "Bulk Tiered Volume Price Calc", "Calculate unit price and savings across bulk discount tiers", listOf("bulk", "wholesale", "discount", "pricing"),
            listOf(
                ToolField.NumberField("qty", "Quantity", "120", "120", false),
                ToolField.NumberField("pr", "Base Unit Price ($)", "25", "25"),
                ToolField.NumberField("disc", "Volume Discount (%)", "15", "15")
            )) { m ->
            val qty = ToolExec.num(m, "qty", 120.0)
            val pr = ToolExec.num(m, "pr", 25.0)
            val disc = ToolExec.num(m, "disc", 15.0) / 100.0
            val eff = pr * (1.0 - disc)
            ToolResultOutput("Total: $${ToolExec.fmt(qty * eff)}", metrics = listOf(ToolResultMetric("Unit Price", "$${ToolExec.fmt(eff)}"), ToolResultMetric("You Save", "$${ToolExec.fmt(qty * pr * disc)}")))
        },
        // 21
        b("biz_po_maker", "Purchase Order (PO) Formatter", "Create structured Purchase Order text for suppliers", listOf("purchase order", "po", "vendor"),
            listOf(
                ToolField.TextField("po", "PO Number", "PO-2026-089", "PO-2026-089"),
                ToolField.TextField("ven", "Vendor Name", "Cloud Packaging Ltd", "Cloud Packaging Ltd"),
                ToolField.TextField("item", "Line Item", "1000x Kraft Boxes @ $0.85", "1000x Kraft Boxes @ $0.85")
            ), "Format PO") { m ->
            val doc = "PURCHASE ORDER #${ToolExec.str(m, "po")}\nDate: ${LocalDate.now()}\nVendor: ${ToolExec.str(m, "ven")}\nOrder Details:\n• ${ToolExec.str(m, "item")}\n\nAuthorized By: Procurement"
            ToolResultOutput("PO #${ToolExec.str(m, "po")}", detailText = doc, copyText = doc)
        },
        // 22
        b("biz_pay_split", "Co-Founder / Partner Profit Split", "Distribute net profit cleanly by equity or partner % shares", listOf("equity", "split", "profit", "partners"),
            listOf(
                ToolField.NumberField("net", "Net Profit ($)", "12000", "12000"),
                ToolField.TextField("shares", "Partner:Percent", "Ali:50, Sara:30, Zain:20", "Ali:50, Sara:30, Zain:20")
            )) { m ->
            val net = ToolExec.num(m, "net", 12000.0)
            val lines = ToolExec.str(m, "shares").split(",").mapNotNull { part ->
                val kv = part.split(":")
                if (kv.size == 2) {
                    val pct = kv[1].trim().toDoubleOrNull() ?: 0.0
                    "${kv[0].trim()} (${ToolExec.fmt(pct, 1)}%): $${ToolExec.fmt(net * pct / 100.0)}"
                } else null
            }
            val d = lines.joinToString("\n")
            ToolResultOutput("${lines.size} Partner Payouts", detailText = d, copyText = d)
        },
        // 23
        b("biz_stripe_fee", "Card / Stripe Fee Reverse Calculator", "Calculate gross amount to charge so you net exact target ($)", listOf("stripe", "paypal", "fee", "checkout"),
            listOf(
                ToolField.NumberField("net", "Desired Net Payout ($)", "100", "100"),
                ToolField.NumberField("pct", "Gateway % Fee", "2.9", "2.9"),
                ToolField.NumberField("fix", "Fixed Fee ($)", "0.30", "0.30")
            )) { m ->
            val net = ToolExec.num(m, "net", 100.0)
            val pct = ToolExec.num(m, "pct", 2.9) / 100.0
            val fix = ToolExec.num(m, "fix", 0.30)
            val charge = (net + fix) / (1.0 - pct).coerceAtLeast(0.1)
            ToolResultOutput("Charge: $${ToolExec.fmt(charge)}", metrics = listOf(ToolResultMetric("Gateway Fee", "$${ToolExec.fmt(charge - net)}")))
        },
        // 24
        b("biz_annual_leave", "Workdays & Business Days Counter", "Count Mon–Fri working days between two YYYY-MM-DD dates", listOf("workdays", "business days", "hr"),
            listOf(
                ToolField.TextField("d1", "Start Date", LocalDate.now().toString(), LocalDate.now().toString()),
                ToolField.TextField("d2", "End Date", LocalDate.now().plusDays(14).toString(), LocalDate.now().plusDays(14).toString())
            )) { m ->
            val start = runCatching { LocalDate.parse(ToolExec.str(m, "d1").trim()) }.getOrElse { return@b ToolExec.err("Invalid start date") }
            val end = runCatching { LocalDate.parse(ToolExec.str(m, "d2").trim()) }.getOrElse { return@b ToolExec.err("Invalid end date") }
            var cur = if (start <= end) start else end
            val stop = if (start <= end) end else start
            var work = 0; var total = 0
            while (!cur.isAfter(stop) && total < 4000) {
                if (cur.dayOfWeek.value <= 5) work++
                total++
                cur = cur.plusDays(1)
            }
            ToolResultOutput("$work business days", metrics = listOf(ToolResultMetric("Calendar Days", "$total"), ToolResultMetric("Weekend Days", "${total - work}")))
        }
    )
}
