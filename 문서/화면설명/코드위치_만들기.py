"""화면 설명 문서(코드 위치 찾기용)를 만든다.

줄 번호는 손으로 적지 않고, 메서드 이름 등으로 소스에서 찾아 넣는다.
코드를 고친 뒤 저장소 맨 위 폴더에서 다시 실행하면 줄 번호가 새로 맞춰진다.

    python3 문서/화면설명/코드위치_만들기.py

찾지 못한 위치가 있으면 문서를 만들지 않고 어떤 것이 없는지 알려 준다.
"""
import os
import re
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
SRC = os.path.join(ROOT, "src", "dicepos")
OUT_DIR = os.path.dirname(os.path.abspath(__file__))
GITHUB = "https://github.com/juneyoung-goyang/Java-Fan-Club/blob/DICE-POS/src/dicepos/"

missing = []
_cache = {}


def lines_of(path):
    if path not in _cache:
        with open(os.path.join(SRC, path), encoding="utf-8") as f:
            _cache[path] = f.read().split("\n")
    return _cache[path]


def line_no(path, pattern):
    """path 파일에서 pattern(정규식)이 처음 나오는 줄 번호"""
    rx = re.compile(pattern)
    for i, line in enumerate(lines_of(path), 1):
        if rx.search(line):
            return i
    missing.append(f"{path}: {pattern}")
    return 0


def at(path, pattern, name=None):
    """[파일.java:줄](GitHub 링크) `이름`"""
    n = line_no(path, pattern)
    link = f"[{os.path.basename(path)}:{n}]({GITHUB}{path}#L{n})"
    return f"{link} `{name}`" if name else link


def method(path, name, cls=None):
    """메서드 정의 줄: [Menu.java:15](...) `MenuDAO.findByCategory()`"""
    label = f"{cls}.{name}()" if cls else f"{name}()"
    return at(path, r"^\s+[\w<>\[\], ]+\s" + re.escape(name) + r"\(.*\)\s*(throws [\w, ]+)?\s*\{", label)


def uses(word, exclude=()):
    """word가 쓰인 파일과 첫 줄 (자기 파일 제외)"""
    found = []
    for dirpath, _, files in sorted(os.walk(SRC)):
        for fn in sorted(files):
            if not fn.endswith(".java"):
                continue
            path = os.path.relpath(os.path.join(dirpath, fn), SRC).replace(os.sep, "/")
            if path in exclude:
                continue
            for i, line in enumerate(lines_of(path), 1):
                if re.search(word, line) and not line.strip().startswith(("//", "*", "/**")):
                    found.append(f"[{fn}:{i}]({GITHUB}{path}#L{i})")
                    break
    return ", ".join(found) if found else "-"


def table(rows):
    out = ["| 번호 | 화면 부분 | 만드는 곳 | 누르거나 고르면 실행되는 곳 |", "|---|---|---|---|"]
    for r in rows:
        out.append("| " + " | ".join(c.replace("\n", "<br>") for c in r) + " |")
    return out


def flow(title, steps):
    return [f"**{title}**", ""] + [f"{i}. {s}" for i, s in enumerate(steps, 1)] + [""]


def img(file):
    from urllib.parse import quote
    return f"![{file}]({quote(file)}.png)"


# ---------------------------------------------------------------- ④ 박준영
MP, MD = "menu/MenuPanel.java", "menu/MenuDAO.java"
PP, PD = "menu/PurchaseOrderPanel.java", "menu/PurchaseOrderDAO.java"
FR, TH, PM = "main/PosMainFrame.java", "common/Theme.java", "main/PosMain.java"
GD = "game/GameDAO.java"


def doc4():
    commit = subprocess.run(["git", "-C", ROOT, "rev-parse", "--short", "HEAD"],
                            capture_output=True, text=True).stdout.strip()
    L = ["# ④ 박준영 — 화면 설명 (코드 위치 찾기용)", "",
         "**보는 법:** 그림의 빨간 번호 → 아래 표에서 같은 번호 → `파일:줄`을 누르면 GitHub에서 그 줄이 열린다.",
         "",
         "- **만드는 곳**: 그 부분(패널·버튼·표)을 `new` 해서 붙이는 코드",
         "- **실행되는 곳**: 버튼을 누르거나 줄을 고르면 불리는 메서드, 그 메서드가 부르는 DAO",
         f"- 줄 번호 기준: `DICE-POS` 브랜치 커밋 `{commit}`. 코드가 바뀌면 `python3 문서/화면설명/코드위치_만들기.py`로 다시 만든다.",
         "",
         "## 목차", "",
         "1. [메뉴 관리 (+ 모든 화면의 바깥 틀)](#1-메뉴-관리--모든-화면의-바깥-틀)",
         "2. [발주 관리](#2-발주-관리)",
         "3. [다른 사람 화면이 쓰는 내 코드](#3-다른-사람-화면이-쓰는-내-코드)",
         "4. [파일 → 화면 거꾸로 찾기](#4-파일--화면-거꾸로-찾기)",
         "", "---", "",
         "## 1. 메뉴 관리 (+ 모든 화면의 바깥 틀)", "",
         img("④박준영_1_메뉴관리"), "",
         "### 번호별 코드 위치", ""]
    L += table([
        ("①", "제목 줄",
         f"{method(FR, 'makeAdminTop')}\n→ {method(TH, 'logoBar', 'Theme')}",
         f"[관리자 창 닫기] {at(FR, r'closeButton.addActionListener')} → {method(FR, 'closeAdmin')}"),
        ("②", "왼쪽 메뉴",
         f"{method(FR, 'makeSide')}\n버튼 하나하나: {method(FR, 'addScreen')}\n화면 등록: {at(PM, r'addScreen\(\"메뉴 관리\"', 'PosMain.main()')}",
         f"{method(FR, 'open')} → {method(FR, 'markCurrent')} (지금 버튼만 회색)"),
        ("③", "가운데 화면 자리",
         f"{at(FR, r'JPanel center = ', 'center (CardLayout)')}",
         f"{method(FR, 'open')}: `cards.show(center, 이름)`\n→ {method(FR, 'refreshCurrent')} → 각 화면의 `refresh()`"),
        ("④", "분류 버튼 (전체·음료·간식·식사)",
         f"{at(MP, r'JPanel top = ', 'MenuPanel()')}",
         f"{at(MP, r'b.addActionListener', '람다')} → {method(MP, 'refresh')}"),
        ("⑤", "메뉴 표",
         f"{at(MP, r'JTable table = ', 'table')}\n품절 색: {at(MP, r'setDefaultRenderer', '렌더러')}",
         f"채우기: {method(MP, 'refresh')} → {method(MD, 'findByCategory', 'MenuDAO')}\n줄 클릭: {at(MP, r'table.addMouseListener')} → {method(MP, 'fillForm')}"),
        ("⑥", "입력 폼",
         f"{at(MP, r'JPanel form = ', 'form (GridBagLayout)')}\n한 줄씩: {method(MP, 'addRow')}",
         f"품절 체크: {at(MP, r'soldOutCheck.addItemListener')} → {method(MP, 'changeSoldOut')} → {method(MD, 'setSoldOut', 'MenuDAO')}"),
        ("⑦", "추가·수정·삭제·새로 입력",
         f"{at(MP, r'JPanel buttons = ', 'buttons (GridLayout 2×2)')}\n연결: {at(MP, r'addButton.addActionListener')}",
         f"추가 {method(MP, 'add')} · 수정 {method(MP, 'edit')}\n삭제 {method(MP, 'delete')} · 새로 입력 {method(MP, 'clearForm')}"),
    ])
    L += ["", "### 버튼에서 DB까지", ""]
    L += flow("[추가]", [
        f"{method(MP, 'add')}",
        f"{method(MP, 'readForm')} — 이름·가격 검사",
        f"{method(MD, 'isNameTaken', 'MenuDAO')} — `SELECT COUNT(*) FROM menu WHERE name = ?`",
        f"{method(MD, 'insert', 'MenuDAO')} — `INSERT INTO menu …`",
        f"{method(MP, 'refresh')} → {method(MP, 'clearForm')}"])
    L += flow("[삭제]", [
        f"{method(MP, 'delete')}",
        f"{method(MD, 'countRecords', 'MenuDAO')} — 주문·결제·발주 기록 수. 0보다 크면 막고 품절 처리 안내",
        f"{method(MD, 'delete', 'MenuDAO')} — `DELETE FROM menu WHERE menu_id = ?`"])
    L += flow("품절 체크박스", [
        f"{method(MP, 'changeSoldOut')} — 재고 0이면 품절을 못 풂",
        f"{method(MD, 'setSoldOut', 'MenuDAO')} — `UPDATE menu SET sold_out = ?`"])

    L += ["---", "", "## 2. 발주 관리", "",
          img("④박준영_2_발주관리"), "",
          "### 번호별 코드 위치", ""]
    L += table([
        ("①", "위 묶음 \"발주할 품목\"", f"{at(PP, r'JPanel cartBox = ', 'cartBox')}", "-"),
        ("②", "입력 줄 (구분·품목·수량·단가·담기)",
         f"{at(PP, r'JPanel inputRow = ', 'inputRow')}",
         f"[메뉴]/[보드게임]: {at(PP, r'menuToggle.addItemListener')} → {method(PP, 'loadItems')}\n"
         f"  → {method(MD, 'findByCategory', 'MenuDAO')} 또는 {method(GD, 'findAll', 'GameDAO')}\n"
         f"품목 고르기: {at(PP, r'itemCombo.addItemListener')} → {method(PP, 'loadLastCost')} → {method(PD, 'lastUnitCost', 'PurchaseOrderDAO')}\n"
         f"[담기]: {method(PP, 'put')}"),
        ("③", "장바구니 표", f"{at(PP, r'JTable cartTable = ', 'cartTable')}", f"다시 그리기: {method(PP, 'showCart')}"),
        ("④", "거래처·빼기·총액·발주 요청",
         f"{at(PP, r'JPanel cartButtons = ', 'cartButtons')}",
         f"[빼기] {method(PP, 'removeFromCart')}\n[발주 요청] {method(PP, 'order')} → {method(PD, 'save', 'PurchaseOrderDAO')}"),
        ("⑤", "아래 묶음 \"발주 내역\"", f"{at(PP, r'JPanel historyBox = ', 'historyBox')}", "-"),
        ("⑥", "발주 목록 표",
         f"{at(PP, r'JTable orderTable = ', 'orderTable')}",
         f"채우기: {method(PP, 'loadOrders')} → {method(PD, 'findAll', 'PurchaseOrderDAO')}\n"
         f"줄 고르기: {at(PP, r'addListSelectionListener')} → {method(PP, 'showDetails')}"),
        ("⑦", "상세 표", f"{at(PP, r'UIUtil.table\(detailModel\)', 'lists')}",
         f"{method(PP, 'showDetails')} → {method(PD, 'findDetails', 'PurchaseOrderDAO')}"),
        ("⑧", "입고 처리·발주 취소",
         f"{at(PP, r'JPanel orderButtons = ', 'orderButtons')}",
         f"[입고 처리] {method(PP, 'receive')} → {method(PD, 'receive', 'PurchaseOrderDAO')}\n[발주 취소] {method(PP, 'cancelOrder')} → {method(PD, 'cancel', 'PurchaseOrderDAO')}"),
    ])
    L += ["", "### 버튼에서 DB까지", ""]
    L += flow("[발주 요청] — 발주 + 상세를 한 트랜잭션으로", [
        f"{method(PP, 'order')}",
        f"{method(PD, 'save', 'PurchaseOrderDAO')}",
        f"{at(PD, r'setAutoCommit\(false\)', '트랜잭션 시작')}",
        f"{at(PD, r'INSERT INTO purchase_order ', '발주 한 줄')} → {at(PD, r'INSERT INTO purchase_order_detail', '품목마다 상세')}",
        f"{at(PD, r'con.commit\(\)', 'commit')} / 오류면 {at(PD, r'con.rollback\(\)', 'rollback')}"])
    rcv = line_no(PD, r"public void receive\(")
    L += flow("[입고 처리] — 상태 변경 + 재고 증가를 한 트랜잭션으로", [
        f"{method(PP, 'receive')}",
        f"{method(PD, 'receive', 'PurchaseOrderDAO')}",
        f"{at(PD, r'SET status = .입고.', 'UPDATE … status = 입고')}",
        f"{at(PD, r'SELECT item_type, menu_id', '상세 읽기')}",
        f"메뉴면 {method(MD, 'increaseStock', 'MenuDAO')}, 보드게임이면 ③ {method(GD, 'increaseStock', 'GameDAO')}",
        "같은 `Connection con`을 넘겨서 하나라도 실패하면 전부 rollback"])

    L += ["---", "", "## 3. 다른 사람 화면이 쓰는 내 코드", "",
          "| 내 코드 | 하는 일 | 쓰는 곳 |", "|---|---|---|"]
    rows3 = [
        (method(TH, "apply", "Theme"), "프로그램 시작 때 글꼴·색 한 번에 설정", uses(r"Theme\.apply\(", (TH,))),
        (method(TH, "logoBar", "Theme"), "맨 위 제목 줄", uses(r"Theme\.logoBar\(", (TH,))),
        (method(TH, "card", "Theme"), "회색 테두리 묶음", uses(r"Theme\.card\(", (TH,))),
        (method(TH, "big", "Theme"), "큰 글자 버튼", uses(r"Theme\.big\(", (TH,))),
        (method(TH, "danger", "Theme"), "빨간 버튼 (삭제·취소)", uses(r"Theme\.danger\(", (TH,))),
        (method(TH, "primary", "Theme"), "고른 버튼 표시", uses(r"Theme\.primary\(", (TH,))),
        (at("common/Refreshable.java", r"interface Refreshable", "Refreshable"), "화면을 다시 읽는 약속 (`refresh()`)",
         uses(r"implements .*Refreshable", ("common/Refreshable.java",))),
        (method(FR, "addScreen"), "왼쪽 메뉴 버튼 + 가운데 화면 등록", uses(r"\.addScreen\(", (FR,))),
        (method(MD, "findByCategory", "MenuDAO"), "분류별 메뉴 목록", uses(r"MenuDAO\(\)\.findByCategory|menuDAO\.findByCategory", (MD, MP))),
        (method(MD, "decreaseStock", "MenuDAO"), "주문할 때 재고 빼기 (주문 트랜잭션 안)", uses(r"\.decreaseStock\(", (MD,))),
        (method(MD, "increaseStock", "MenuDAO"), "주문 취소·입고 때 재고 더하기", uses(r"menuDAO\.increaseStock\(", (MD,))),
    ]
    L += ["| " + " | ".join(r) + " |" for r in rows3]

    L += ["", "## 4. 파일 → 화면 거꾸로 찾기", "",
          "| 파일 | 이 파일이 만드는 화면·부분 |", "|---|---|"]
    rows4 = [
        (PM, "프로그램 시작: 직원 창·관리자 창을 만들고 화면을 `addScreen`으로 등록"),
        (FR, "모든 POS 화면의 바깥 틀 — 1번 그림 ①②③"),
        (TH, "모든 화면의 색·글꼴·버튼 모양 (3번 표)"),
        ("common/Refreshable.java", "화면 갱신 interface (3번 표)"),
        (MP, "메뉴 관리 — 1번 그림 ④~⑦"),
        (MD, "메뉴 관리 전부, 발주 관리 ② 품목 목록·⑧ 입고, ⑥ 손님 주문(재고 차감)"),
        ("menu/MenuDTO.java", "메뉴 한 개 데이터 (번호·이름·분류·가격·재고·품절)"),
        (PP, "발주 관리 — 2번 그림 ①~⑧"),
        (PD, "발주 관리의 DB 작업 (단가·저장·목록·상세·취소·입고)"),
        ("menu/PurchaseOrderDTO.java", "발주 한 건 데이터 (⑥ 목록 한 줄)"),
        ("menu/PurchaseDetailDTO.java", "발주 품목 한 줄 데이터 (③ 장바구니 한 줄)"),
    ]
    for path, what in rows4:
        L.append(f"| [{path}]({GITHUB}{path}) | {what} |")
    L.append("")
    return "\n".join(L)


if __name__ == "__main__":
    text = doc4()
    if missing:
        print("소스에서 찾지 못한 위치가 있어 문서를 만들지 않았습니다:")
        for m in missing:
            print("  -", m)
        sys.exit(1)
    with open(os.path.join(OUT_DIR, "④박준영.md"), "w", encoding="utf-8") as f:
        f.write(text)
    print("④박준영.md 를 만들었습니다.")
