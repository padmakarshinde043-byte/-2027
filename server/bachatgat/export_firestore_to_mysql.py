#!/usr/bin/env python3
"""
Export SmartBachat Plus data from Firebase Firestore (named database)
to a HostKarle MySQL-ready SQL file (`bachatgat_firebase_export.sql`).

Runs directly in Google Cloud Shell with zero extra installs and zero service account keys:
    python3 export_firestore_to_mysql.py
"""
import datetime
import json
import subprocess
import sys
import urllib.error
import urllib.parse
import urllib.request

PROJECT_ID = "sugarcane-c2af2"
DATABASE_ID = "ai-studio-android-2027-cdec70bf-08de-4060-89c4-814816140278"
BASE_URL = (
    f"https://firestore.googleapis.com/v1/projects/{PROJECT_ID}"
    f"/databases/{DATABASE_ID}/documents"
)
OUTPUT_FILE = "bachatgat_firebase_export.sql"

SUBCOLLECTIONS = [
    "members",
    "transactions",
    "loanAccounts",
    "loanRequests",
    "notices",
    "externalBorrowings",
    "externalInvestments",
]


def get_access_token() -> str:
    try:
        out = subprocess.check_output(
            ["gcloud", "auth", "print-access-token"], text=True
        ).strip()
        if not out:
            raise RuntimeError("Empty access token")
        return out
    except Exception as exc:
        print(f"ERROR: Could not get gcloud access token: {exc}", file=sys.stderr)
        print("Run `gcloud auth login` first (inside Cloud Shell it is automatic).", file=sys.stderr)
        sys.exit(1)


def parse_firestore_value(val):
    if not isinstance(val, dict):
        return None
    if "stringValue" in val:
        return val["stringValue"]
    if "integerValue" in val:
        return int(val["integerValue"])
    if "doubleValue" in val:
        return float(val["doubleValue"])
    if "booleanValue" in val:
        return bool(val["booleanValue"])
    if "nullValue" in val:
        return None
    if "timestampValue" in val:
        return iso_to_millis(val["timestampValue"])
    return None


def iso_to_millis(raw) -> int:
    if isinstance(raw, (int, float)):
        return int(raw)
    if not isinstance(raw, str) or not raw:
        return now_millis()
    s = raw.strip()
    if s.endswith("Z"):
        s = s[:-1] + "+00:00"
    # Truncate nanoseconds to microseconds for Python <3.11 compatibility
    if "." in s:
        head, rest = s.split(".", 1)
        tz_pos = max(rest.find("+"), rest.find("-"))
        if tz_pos != -1:
            frac = rest[:tz_pos][:6]
            tz = rest[tz_pos:]
            s = f"{head}.{frac}{tz}"
        else:
            s = f"{head}.{rest[:6]}"
    try:
        dt = datetime.datetime.fromisoformat(s)
        if dt.tzinfo is None:
            dt = dt.replace(tzinfo=datetime.timezone.utc)
        return int(dt.timestamp() * 1000)
    except Exception:
        return now_millis()


def now_millis() -> int:
    return int(datetime.datetime.now(datetime.timezone.utc).timestamp() * 1000)


def decode_doc(doc: dict) -> dict:
    name = doc.get("name", "")
    doc_id = name.rsplit("/", 1)[-1] if "/" in name else ""
    fields = {}
    for k, v in (doc.get("fields") or {}).items():
        fields[k] = parse_firestore_value(v)
    fields["_id"] = doc_id
    return fields


def fetch_collection(path: str, token: str) -> list:
    docs = []
    page_token = None
    while True:
        params = {"pageSize": "300"}
        if page_token:
            params["pageToken"] = page_token
        url = f"{BASE_URL}/{path}?{urllib.parse.urlencode(params)}"
        req = urllib.request.Request(
            url,
            headers={"Authorization": f"Bearer {token}"},
        )
        try:
            with urllib.request.urlopen(req, timeout=30) as resp:
                data = json.loads(resp.read().decode("utf-8"))
        except urllib.error.HTTPError as err:
            body = err.read().decode("utf-8", errors="replace")
            if err.code == 404:
                return docs
            print(f"ERROR fetching {path}: HTTP {err.code} — {body}", file=sys.stderr)
            sys.exit(1)
        for doc in data.get("documents", []):
            docs.append(decode_doc(doc))
        page_token = data.get("nextPageToken")
        if not page_token:
            break
    return docs


def sql_val(v) -> str:
    if v is None:
        return "NULL"
    if isinstance(v, bool):
        return "1" if v else "0"
    if isinstance(v, int):
        return str(v)
    if isinstance(v, float):
        return repr(v)
    s = str(v)
    s = (
        s.replace("\\", "\\\\")
        .replace("\x00", "\\0")
        .replace("\n", "\\n")
        .replace("\r", "\\r")
        .replace("\x1a", "\\Z")
        .replace("'", "\\'")
    )
    return f"'{s}'"


def s_str(val, default="", max_len=None) -> str:
    out = default if val is None else str(val)
    if max_len is not None:
        out = out[:max_len]
    return out


def s_num(val, default=0.0) -> float:
    if val is None or val == "":
        return float(default)
    try:
        return float(val)
    except Exception:
        return float(default)


def s_int(val, default=0) -> int:
    if val is None or val == "":
        return int(default)
    try:
        return int(float(val))
    except Exception:
        return int(default)


def s_opt_hash(val):
    if not isinstance(val, str):
        return None
    h = val.strip()
    return h[:255] if h else None


def insert_sql(table: str, cols: list, vals: list, update_cols: list) -> str:
    col_str = ", ".join(f"`{c}`" for c in cols)
    val_str = ", ".join(sql_val(v) for v in vals)
    upd_str = ", ".join(f"`{c}` = VALUES(`{c}`)" for c in update_cols)
    return (
        f"INSERT INTO `{table}` ({col_str}) VALUES ({val_str}) "
        f"ON DUPLICATE KEY UPDATE {upd_str};"
    )


def build_sql_for_group(group: dict, subs: dict) -> list:
    now = now_millis()
    lines = []
    gid = s_str(group["_id"], max_len=40).upper()
    est_raw = group.get("establishmentDateMillis")
    est = int(est_raw) if isinstance(est_raw, (int, float)) and est_raw > 0 else None

    lines.append(f"\n-- Group: {gid}")
    g_cols = [
        "id", "name", "monthly_saving_amount", "interest_rate_percent",
        "secondary_interest_rate_percent", "late_fee_amount", "due_day_of_month",
        "daily_fine_amount", "bank_name", "establishment_date_millis",
        "president_name", "president_phone", "secretary_name", "secretary_phone",
        "start_month", "start_year", "president_password_hash",
        "secretary_password_hash", "elevated_password_hash", "sync_version",
        "created_at_millis", "updated_at_millis",
    ]
    g_vals = [
        gid,
        s_str(group.get("name"), gid, 120),
        s_num(group.get("monthlySavingAmount"), 1000),
        s_num(group.get("interestRatePercent"), 1),
        s_num(group.get("secondaryInterestRatePercent"), 2),
        s_num(group.get("lateFeeAmount"), 50),
        s_int(group.get("dueDayOfMonth"), 3),
        s_num(group.get("dailyFineAmount"), 5),
        s_str(group.get("bankName"), "", 120),
        est,
        s_str(group.get("presidentName"), "", 100),
        s_str(group.get("presidentPhone"), "", 25),
        s_str(group.get("secretaryName"), "", 100),
        s_str(group.get("secretaryPhone"), "", 25),
        s_int(group.get("startMonth"), 1),
        s_int(group.get("startYear"), 2026),
        s_opt_hash(group.get("presidentPasswordHash")),
        s_opt_hash(group.get("secretaryPasswordHash")),
        s_opt_hash(group.get("elevatedPasswordHash")),
        max(1, s_int(group.get("syncVersion"), 1)),
        s_int(group.get("createdAt"), now),
        s_int(group.get("updatedAt"), now),
    ]
    lines.append(insert_sql("bg_groups", g_cols, g_vals, g_cols[1:]))

    for m in subs.get("members", []):
        mid = s_str(m["_id"], max_len=128)
        role = s_str(m.get("role"), "MEMBER", 20).upper()
        if role not in ("PRESIDENT", "SECRETARY", "TREASURER", "MEMBER"):
            role = "MEMBER"
        cols = [
            "id", "group_id", "name", "phone", "email", "role",
            "joined_at_millis", "password_hash", "updated_at_millis",
        ]
        vals = [
            mid, gid,
            s_str(m.get("name"), "", 100),
            s_str(m.get("phone"), "", 25),
            s_str(m.get("email"), "", 160),
            role,
            s_int(m.get("joinedAtMillis"), now),
            s_str(m.get("passwordHash"), "", 255),
            s_int(m.get("updatedAt"), now),
        ]
        lines.append(insert_sql("bg_members", cols, vals, cols[1:]))

    for tx in subs.get("transactions", []):
        tid = s_str(tx["_id"], max_len=128)
        mid = tx.get("memberId")
        mid = s_str(mid, max_len=128) if mid else None
        lid = tx.get("loanId")
        lid = s_str(lid, max_len=128) if lid else None
        rate = tx.get("interestRatePercent")
        rate = s_num(rate) if rate is not None else None
        ym = tx.get("billingYearMonth")
        ym = s_str(ym, max_len=12) if ym else None
        cols = [
            "id", "group_id", "member_id", "type", "amount", "date_millis",
            "note", "loan_id", "interest_rate_percent", "billing_year_month",
            "created_at_millis", "updated_at_millis",
        ]
        vals = [
            tid, gid, mid,
            s_str(tx.get("type"), "", 50).upper(),
            s_num(tx.get("amount"), 0.01),
            s_int(tx.get("dateMillis"), now),
            s_str(tx.get("note"), "", 200),
            lid, rate, ym,
            s_int(tx.get("createdAt"), now),
            s_int(tx.get("updatedAt"), now),
        ]
        lines.append(insert_sql("bg_transactions", cols, vals, cols[1:]))

    for l in subs.get("loanAccounts", []):
        lid = s_str(l["_id"], max_len=128)
        status = "CLOSED" if s_str(l.get("status"), "ACTIVE").upper() == "CLOSED" else "ACTIVE"
        cols = [
            "id", "group_id", "member_id", "principal_amount",
            "remaining_principal", "interest_rate_percent",
            "disbursed_at_millis", "status", "note", "updated_at_millis",
        ]
        vals = [
            lid, gid,
            s_str(l.get("memberId"), "", 128),
            s_num(l.get("principalAmount"), 0.01),
            s_num(l.get("remainingPrincipal"), 0),
            s_num(l.get("interestRatePercent"), 1),
            s_int(l.get("disbursedAtMillis"), now),
            status,
            s_str(l.get("note"), "", 200),
            s_int(l.get("updatedAt"), now),
        ]
        lines.append(insert_sql("bg_loan_accounts", cols, vals, cols[1:]))

    for r in subs.get("loanRequests", []):
        rid = s_str(r["_id"], max_len=128)
        status = s_str(r.get("status"), "PENDING").upper()
        if status not in ("PENDING", "APPROVED", "REJECTED"):
            status = "PENDING"
        cols = [
            "id", "group_id", "member_id", "requested_amount",
            "interest_rate_percent", "requested_at_millis",
            "status", "note", "updated_at_millis",
        ]
        vals = [
            rid, gid,
            s_str(r.get("memberId"), "", 128),
            s_num(r.get("requestedAmount"), 0.01),
            s_num(r.get("interestRatePercent"), 1),
            s_int(r.get("requestedAtMillis"), now),
            status,
            s_str(r.get("note"), "", 200),
            s_int(r.get("updatedAt"), now),
        ]
        lines.append(insert_sql("bg_loan_requests", cols, vals, cols[1:]))

    for n in subs.get("notices", []):
        nid = s_str(n["_id"], max_len=128)
        cols = [
            "id", "group_id", "title", "content",
            "created_at_millis", "created_by_role", "updated_at_millis",
        ]
        vals = [
            nid, gid,
            s_str(n.get("title"), "", 160),
            s_str(n.get("content"), "", 2000),
            s_int(n.get("createdAtMillis"), now),
            s_str(n.get("createdByRole"), "", 40),
            s_int(n.get("updatedAt"), now),
        ]
        lines.append(insert_sql("bg_notices", cols, vals, cols[1:]))

    for b in subs.get("externalBorrowings", []):
        bid = s_str(b["_id"], max_len=128)
        status = "CLOSED" if s_str(b.get("status"), "ACTIVE").upper() == "CLOSED" else "ACTIVE"
        cols = [
            "id", "group_id", "source_type", "lender_name",
            "principal_amount", "remaining_principal", "interest_rate_percent",
            "interest_rate_basis", "interest_interval", "custom_interval_days",
            "start_date_millis", "status", "note", "updated_at_millis",
        ]
        vals = [
            bid, gid,
            s_str(b.get("sourceType"), "BANK", 30),
            s_str(b.get("lenderName"), "", 120),
            s_num(b.get("principalAmount"), 0.01),
            s_num(b.get("remainingPrincipal"), 0),
            s_num(b.get("interestRatePercent"), 1),
            s_str(b.get("interestRateBasis"), "MONTHLY", 20),
            s_str(b.get("interestInterval"), "MONTHLY", 20),
            s_int(b.get("customIntervalDays"), 30),
            s_int(b.get("startDateMillis"), now),
            status,
            s_str(b.get("note"), "", 200),
            s_int(b.get("updatedAt"), now),
        ]
        lines.append(insert_sql("bg_external_borrowings", cols, vals, cols[1:]))

    for inv in subs.get("externalInvestments", []):
        iid = s_str(inv["_id"], max_len=128)
        status = "CLOSED" if s_str(inv.get("status"), "ACTIVE").upper() == "CLOSED" else "ACTIVE"
        cols = [
            "id", "group_id", "investment_type", "institution_name",
            "principal_amount", "remaining_principal", "interest_rate_percent",
            "interest_rate_basis", "start_date_millis", "maturity_date_millis",
            "status", "note", "updated_at_millis",
        ]
        vals = [
            iid, gid,
            s_str(inv.get("investmentType"), "BANK_FD", 30),
            s_str(inv.get("institutionName"), "", 120),
            s_num(inv.get("principalAmount"), 0.01),
            s_num(inv.get("remainingPrincipal"), 0),
            s_num(inv.get("interestRatePercent"), 7),
            s_str(inv.get("interestRateBasis"), "ANNUAL", 20),
            s_int(inv.get("startDateMillis"), now),
            s_int(inv.get("maturityDateMillis"), 0),
            status,
            s_str(inv.get("note"), "", 200),
            s_int(inv.get("updatedAt"), now),
        ]
        lines.append(insert_sql("bg_external_investments", cols, vals, cols[1:]))

    return lines


def main():
    token = get_access_token()
    print(f"Reading Firestore database '{DATABASE_ID}' in project '{PROJECT_ID}'...")
    groups = fetch_collection("bachatGats", token)
    print(f"Found {len(groups)} group(s).")

    sql_lines = [
        "-- SmartBachat Plus Firebase -> HostKarle MySQL export",
        "SET NAMES utf8mb4;",
        "SET FOREIGN_KEY_CHECKS = 0;",
    ]

    summary = []
    for g in groups:
        gid = g["_id"]
        subs = {}
        counts = {}
        for sub in SUBCOLLECTIONS:
            items = fetch_collection(f"bachatGats/{urllib.parse.quote(gid)}/{sub}", token)
            subs[sub] = items
            counts[sub] = len(items)
        sql_lines.extend(build_sql_for_group(g, subs))
        summary.append((gid, g.get("name", ""), counts))
        print(f"  - {gid} ({g.get('name', '')}): {counts}")

    sql_lines.append("\nSET FOREIGN_KEY_CHECKS = 1;\n")

    with open(OUTPUT_FILE, "w", encoding="utf-8") as f:
        f.write("\n".join(sql_lines))

    print(f"\nDONE! Saved {OUTPUT_FILE} ({len(groups)} groups).")
    print("Now download it from Cloud Shell and import in HostKarle phpMyAdmin -> savezpsc_bachatgat.")


if __name__ == "__main__":
    main()
