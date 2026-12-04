"""화면 구현 공부 문서를 만든다.

문서 속 코드 조각과 줄 번호는 손으로 붙여 넣지 않고, 이 스크립트가 소스에서 잘라 온다.
코드를 고친 뒤 저장소 맨 위 폴더에서 다시 실행하면 문서의 코드도 새 코드로 바뀐다.

    python3 문서/화면설명/코드위치_만들기.py

소스에서 찾지 못한 조각이 있으면 문서를 만들지 않고 무엇이 없는지 알려 준다.
"""
import os
import re
import subprocess
import sys
from urllib.parse import quote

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


def find(path, pattern, after=1):
    rx = re.compile(pattern)
    for i, line in enumerate(lines_of(path), 1):
        if i >= after and rx.search(line):
            return i
    missing.append(f"{path}: {pattern}")
    return 0


def block_end(path, start):
    """start 줄에서 연 중괄호가 닫히는 줄"""
    depth, opened = 0, False
    for i in range(start - 1, len(lines_of(path))):
        line = re.sub(r'"(\\.|[^"\\])*"', '""', lines_of(path)[i])
        depth += line.count("{") - line.count("}")
        opened = opened or "{" in line
        if opened and depth <= 0:
            return i + 1
    return start


def link(path, a, b=None):
    name = os.path.basename(path)
    rng = f"{a}~{b}" if b and b != a else f"{a}"
    anchor = f"#L{a}-L{b}" if b and b != a else f"#L{a}"
    return f"[{name} {rng}줄]({GITHUB}{path}{anchor})"


def code(path, start, end=None):
    """소스 조각을 코드 블록으로. end가 없으면 start에서 시작하는 { } 블록 전체, 정규식이면 그 줄까지"""
    a = find(path, start)
    if not a:
        return ["(코드를 찾지 못함)"]
    b = block_end(path, a) if end is None else find(path, end, a)
    lines = lines_of(path)[a - 1:b]
    indent = min((len(x) - len(x.lstrip()) for x in lines if x.strip()), default=0)
    body = [x[indent:] for x in lines]
    return [link(path, a, b), "", "```java"] + body + ["```", ""]


def at(path, pattern):
    n = find(path, pattern)
    return link(path, n)


def img(file):
    return f"![{file}]({quote(file)}.png)"


def uses(word, exclude=()):
    found = []
    for dirpath, _, files in sorted(os.walk(SRC)):
        for fn in sorted(files):
            if not fn.endswith(".java"):
                continue
            path = os.path.relpath(os.path.join(dirpath, fn), SRC).replace(os.sep, "/")
            if path in exclude:
                continue
            for i, line in enumerate(lines_of(path), 1):
                if re.search(word, line):
                    found.append(f"[{fn[:-5]}]({GITHUB}{path}#L{i})")
                    break
    return ", ".join(found) if found else "-"


def p(*text):
    """문단: 한 줄씩 이어 붙인다"""
    return list(text) + [""]


# =============================================================== ④ 박준영
MP, MD = "menu/MenuPanel.java", "menu/MenuDAO.java"
PP, PD = "menu/PurchaseOrderPanel.java", "menu/PurchaseOrderDAO.java"
FR, TH, PM = "main/PosMainFrame.java", "common/Theme.java", "main/PosMain.java"
RF = "common/Refreshable.java"


def doc4():
    commit = subprocess.run(["git", "-C", ROOT, "rev-parse", "--short", "HEAD"],
                            capture_output=True, text=True).stdout.strip()
    L = []
    L += p("# ④ 박준영 — 화면은 이렇게 만들었다")
    L += p("이 문서는 \"이 화면이 어떻게 구현되어 있지?\"를 공부하기 위한 문서다.",
           "화면마다 **완성 화면 → 뼈대(레이아웃) → 데이터 채우기 → 버튼 동작** 순서로, 실제 코드를 잘라 와서 한 단계씩 설명한다.",
           "코드 위의 `파일 n~m줄`을 누르면 GitHub에서 그 부분이 열린다.")
    L += p(f"> 코드 조각은 `DICE-POS` 커밋 `{commit}` 기준이다. 코드를 고쳤으면 `python3 문서/화면설명/코드위치_만들기.py`로 다시 만든다.")
    L += p("## 목차", "",
           "0. [모든 화면의 공통 틀 — PosMainFrame](#0-모든-화면의-공통-틀--posmainframe)",
           "1. [메뉴 관리 — MenuPanel](#1-메뉴-관리--menupanel)",
           "2. [발주 관리 — PurchaseOrderPanel](#2-발주-관리--purchaseorderpanel)",
           "3. [다른 사람 화면이 쓰는 내 코드](#3-다른-사람-화면이-쓰는-내-코드)")

    # ------------------------------------------------------------ 0. 공통 틀
    L += p("---", "", "## 0. 모든 화면의 공통 틀 — PosMainFrame")
    L += p(img("④박준영_1_메뉴관리"))
    L += p("그림의 ① 제목 줄, ② 왼쪽 메뉴, ③ 가운데 자리가 공통 틀이다.",
           "팀원 6명의 화면(JPanel)은 모두 ③ 자리에 끼워진다. 그래서 각자 자기 화면만 만들면 되고, 창·메뉴·전환은 이 틀이 맡는다.")

    L += p("### 0-1. 프로그램이 켜지는 순서")
    L += code(PM, r"public static void main")
    L += p("1. `Theme.apply()`로 글꼴·색을 먼저 정한다. 화면을 만들기 **전에** 불러야 모든 화면에 적용된다.",
           "2. 창(`PosMainFrame`)을 직원용·관리자용 두 개 만든다. 같은 클래스를 `true`/`false`로 다르게 쓴다.",
           "3. `addScreen(이름, 화면)`으로 각자 만든 화면을 등록한다. 이 한 줄이 왼쪽 버튼과 가운데 화면을 함께 만든다.",
           "4. 직원 창만 보여 준다. 관리자 창은 [관리자 창 열기]를 누르고 관리자 확인을 통과해야 나온다.")

    L += p("### 0-2. 창의 뼈대: JFrame + BorderLayout")
    L += code(FR, r"public PosMainFrame\(boolean", r"add\(makeSide\(\)")
    L += p("JFrame은 기본이 BorderLayout이라 `add(무엇, 위치)`로 붙인다.", "",
           "| 위치 | 붙이는 것 | 그림 |", "|---|---|---|",
           f"| CENTER | `center` — CardLayout 패널 ({at(FR, r'JPanel center = ')}) | ③ |",
           f"| WEST | `makeSide()` — 왼쪽 메뉴 ({at(FR, r'JPanel makeSide\(\)')}) | ② |",
           f"| NORTH | 직원 창은 `makeStaffTop()`, 관리자 창은 `makeAdminTop()` ({at(FR, r'JPanel makeAdminTop\(\)')}) | ① |")

    L += p("### 0-3. 화면 등록: addScreen()")
    L += code(FR, r"public void addScreen\(")
    L += p("- `center.add(screen, name)`: CardLayout에 화면을 **이름표를 붙여** 넣는다. 나중에 이름으로 꺼내 보여 준다.",
           "- 버튼을 같이 만들어 `menu`(GridLayout(0, 1): 한 줄에 하나씩)에 붙이고, 누르면 `open(name)`.",
           "- 직원 창은 아무도 출근하지 않았으면 버튼을 꺼 둔다 (`setEnabled`).")

    L += p("### 0-4. 화면 바꾸기: CardLayout + Refreshable")
    L += code(FR, r"void open\(String name\)")
    L += code(FR, r"void refreshCurrent\(\)")
    L += code(RF, r"public interface Refreshable")
    L += p("- `cards.show(center, name)`: CardLayout은 카드를 여러 장 겹쳐 두고 **한 장만** 보여 준다. 화면을 새로 만들지 않고 바꿔 끼우기만 한다.",
           "- 화면을 열 때마다 DB를 다시 읽어야 최신 내용이 보인다. 그런데 틀은 화면이 메뉴 관리인지 결제 내역인지 모른다.",
           "  그래서 `Refreshable` interface를 만들고, \"`refresh()`가 있는 화면이면 불러 준다\"고 약속했다 (`instanceof`로 확인).",
           "  화면마다 `refresh()`를 자기 방식대로 구현한다 → **다형성**.",
           "- `markCurrent()`는 지금 화면의 버튼만 회색(`Theme.primary`)으로 칠한다.")

    L += p("### 0-5. 제목 줄: Theme.logoBar()")
    L += code(TH, r"public static JPanel logoBar\(String logo, String sub, JComponent middle")
    L += p("- 제목 줄도 BorderLayout: WEST 로고, CENTER 가운데(직원 창의 [조리중 주문 n건]), EAST 오른쪽 버튼들.",
           "- 키오스크 창도 같은 `logoBar()`를 써서 모든 창의 제목 줄 모양이 같다.")
    L += code(FR, r"JPanel makeAdminTop\(\)")

    # ------------------------------------------------------------ 1. 메뉴 관리
    L += p("---", "", "## 1. 메뉴 관리 — MenuPanel")
    L += p("그림은 0번 위의 그림을 본다. 이 화면은 그 중 ④~⑦이다.")
    L += p("**한 줄 요약:** 왼쪽 표에서 메뉴를 고르면 오른쪽 폼에 채워지고, 폼을 고쳐 [추가]·[수정]·[삭제]하면 `MenuDAO`가 DB를 바꾼 뒤 표를 다시 읽는다.")
    L += p("### 1-1. 뼈대: 생성자에서 패널을 만들어 붙인다")
    L += code(MP, r"public MenuPanel\(\)", r"add\(right, BorderLayout.EAST\)")
    L += p("화면 전체(`MenuPanel`)가 BorderLayout(8, 8)이고, 세 덩어리를 붙인다.", "",
           "| 위치 | 패널 | Layout | 그림 번호 |", "|---|---|---|---|",
           "| NORTH | `top` 분류 버튼 4개 | FlowLayout(LEFT): 왼쪽부터 나란히 | ④ |",
           "| CENTER | `new JScrollPane(table)` | (남는 자리를 전부 차지) | ⑤ |",
           "| EAST | `right` \"메뉴 정보\" | GridLayout(2, 1): 위 폼, 아래 버튼을 **반반** | ⑥ ⑦ |")
    L += p("짚어 볼 점:", "",
           "- **ButtonGroup**: `JToggleButton` 4개를 한 그룹에 넣으면 하나만 눌린 상태가 된다 (라디오 버튼처럼).",
           "- **CENTER가 가장 크다**: BorderLayout은 NORTH·EAST에 필요한 만큼만 주고 나머지를 CENTER에 준다. 그래서 표가 넓다.",
           "- 폼을 `formHolder`의 NORTH에 한 번 더 넣은 이유: GridLayout(2, 1)은 칸을 꽉 채우도록 늘린다. 폼 줄이 위아래로 늘어나지 않게 NORTH(필요한 높이만)에 넣었다.")
    L += p("**폼 한 줄 만들기: addRow()** — GridBagLayout은 `GridBagConstraints`(gc)로 칸 위치와 늘어나는 비율을 정한다.")
    L += code(MP, r"void addRow\(JPanel form")
    L += p("- `gridx = 0`(왼쪽 칸)에는 이름표, `gridx = 1`(오른쪽 칸)에는 입력칸.",
           "- `weightx = 0` / `1`: 남는 가로 공간을 오른쪽 입력칸만 가져간다. 그래서 이름표는 좁고 입력칸은 넓다.",
           "- 같은 코드를 5번 부르면 이름·분류·가격·재고·품절이 표처럼 정렬된다.")

    L += p("### 1-2. 데이터 채우기: refresh() → MenuDAO")
    L += code(MP, r"public void refresh\(\)")
    L += code(MD, r"public List<MenuDTO> findByCategory\(")
    L += p("- 흐름: **DAO가 DB를 읽어 DTO 리스트로** 돌려준다 → 화면은 리스트를 `model.addRow()`로 표에 옮긴다. 화면 코드에는 SQL이 없다.",
           "- `? = '전체' OR category = ?`: 같은 값을 두 번 넣는다. \"전체\"면 앞 조건이 참이라 모두 나오고, 아니면 그 분류만 나온다. SQL을 두 개 만들지 않아도 된다.",
           "- `ORDER BY FIELD(category, '음료', '간식', '식사')`: 가나다순이 아니라 정한 순서대로 정렬한다.",
           "- `list` 필드에 리스트를 그대로 들고 있다. 표의 n번째 줄 = `list.get(n)`이라서, 고른 줄의 메뉴를 바로 꺼낼 수 있다 (`selected()`).")

    L += p("### 1-3. 표 꾸미기: 셀 렌더러 (그림 ⑤의 회색·빨간 글씨)")
    L += code(MP, r"table.setDefaultRenderer", r"^\s+\}\);")
    L += p("- JTable은 칸을 그릴 때마다 렌더러의 `getTableCellRendererComponent()`를 부른다. 기본 렌더러를 상속해서 **글자색·굵기만** 바꿨다.",
           "- 품절 메뉴 줄은 회색, '품절' 칸(col 5)은 빨간 굵은 글씨.")

    L += p("### 1-4. 줄을 고르면 폼에 채우기: fillForm()")
    L += code(MP, r"table.addMouseListener", r"^\s+\}\);")
    L += code(MP, r"void fillForm\(\)")
    L += p("- `filling = true`로 감싸는 이유: `soldOutCheck.setSelected()`도 체크박스의 ItemListener를 부른다.",
           "  그대로 두면 **줄을 고르기만 해도 품절이 저장**되어 버린다. 그래서 \"지금은 코드가 채우는 중\"이라는 깃발을 세우고, 리스너에서 깃발을 확인한다.")
    L += code(MP, r"soldOutCheck.addItemListener", r"^\s+\}\);")

    L += p("### 1-5. [추가]·[수정]: 폼 검사 → DTO → DAO")
    L += code(MP, r"MenuDTO readForm\(int menuId\)")
    L += code(MP, r"void add\(\)")
    L += code(MD, r"public void insert\(MenuDTO m\)")
    L += p("- `readForm()`이 검사를 한곳에 모았다. 문제가 있으면 경고하고 `null`을 돌려준다 → [추가]·[수정]이 같은 검사를 같이 쓴다.",
           "- 이름 중복은 DB에 물어본다 (`isNameTaken`). 수정할 때는 자기 번호를 빼고 센다 (`menu_id <> ?`).",
           "- `PreparedStatement`의 `?`에 값을 넣는다 → 따옴표 실수와 SQL 주입을 막는다.",
           "- `m.isSoldOut() || m.getStock() == 0`: 재고 0으로 저장하면 자동으로 품절.",
           f"- [수정]도 같은 모양이다: {at(MP, r'void edit\(\)')} → {at(MD, r'public void update\(MenuDTO m\)')}")

    L += p("### 1-6. 품절 체크박스: 누르면 바로 저장")
    L += code(MP, r"void changeSoldOut\(boolean")
    L += p("- 재고가 0인데 품절을 풀려고 하면 막고, 체크를 다시 켠다 (이때도 `filling`으로 리스너가 또 불리지 않게).",
           "- 저장 뒤 `refresh()`를 하면 표가 새로 그려지면서 선택이 풀린다. 그래서 고르던 줄 번호를 기억했다가 다시 선택한다.")

    L += p("### 1-7. [삭제]: 기록이 있으면 지우지 않는다")
    L += code(MP, r"void delete\(\)")
    L += code(MD, r"public int countRecords\(int menuId\)")
    L += p("- 주문·결제·발주 상세가 이 메뉴를 참조(FOREIGN KEY)하고 있으면 지울 수 없다. 지우면 지난 매출 기록이 깨진다.",
           "- 그래서 먼저 세어 보고, 기록이 있으면 \"품절 처리하세요\"라고 안내한다. 서브쿼리 3개를 더해서 한 번에 센다.")

    L += p("### 1-8. 정리", "",
           "| 쓴 것 | 어디에 | 왜 |", "|---|---|---|",
           "| BorderLayout | 화면 전체 | 표(CENTER)를 가장 크게 |",
           "| FlowLayout | 분류 버튼 줄 | 버튼을 크기 그대로 나란히 |",
           "| GridLayout(2, 1) / (2, 2) | 오른쪽 칸 / 버튼 4개 | 같은 크기로 나누기 |",
           "| GridBagLayout | 입력 폼 | 이름표는 좁게, 입력칸은 넓게 |",
           "| ButtonGroup + JToggleButton | 분류 버튼 | 하나만 눌리게 |",
           "| DefaultTableCellRenderer 상속 | 표 | 품절 줄 색 바꾸기 |",
           "| MouseListener / ItemListener / ActionListener | 표 클릭 / 체크박스 / 버튼 | 이벤트 처리 |",
           "| DAO · DTO | MenuDAO, MenuDTO | 화면 코드와 SQL 분리 |",
           "| PreparedStatement | MenuDAO 전부 | `?`로 값 넣기 |")
    L += p("**스스로 확인:**", "",
           "1. `filling` 깃발을 지우면 어떤 일이 생길까?",
           "2. 표에서 줄을 고르면 어떻게 그 줄의 `MenuDTO`를 찾을까?",
           "3. 왜 메뉴를 바로 DELETE 하지 않고 먼저 `countRecords()`를 부를까?")

    # ------------------------------------------------------------ 2. 발주 관리
    L += p("---", "", "## 2. 발주 관리 — PurchaseOrderPanel")
    L += p(img("④박준영_2_발주관리"))
    L += p("**한 줄 요약:** 위에서 품목을 장바구니(`cart` 리스트)에 담아 [발주 요청]하면 발주 1건 + 상세 n건이 **한 트랜잭션**으로 저장된다.",
           "아래에서 발주를 골라 [입고 처리]하면 상태 변경과 재고 증가가 **한 트랜잭션**으로 처리된다.")

    L += p("### 2-1. 뼈대: 위아래 반반")
    L += code(PP, r"public PurchaseOrderPanel\(\)", r"add\(center, BorderLayout.CENTER\)")
    L += p("| 패널 | Layout | 그림 번호 |", "|---|---|---|",
           "| `center` | GridLayout(2, 1): 위·아래 같은 높이 | — |",
           "| `cartBox` \"발주할 품목\" | BorderLayout: NORTH 입력 줄, CENTER 표, SOUTH 버튼 줄 | ① |",
           "| `inputRow` | FlowLayout(LEFT) | ② |",
           "| `cartTable` | JScrollPane 안의 JTable | ③ |",
           "| `cartButtons` | FlowLayout(LEFT) | ④ |",
           "| `historyBox` \"발주 내역\" | BorderLayout: CENTER 표 두 개, SOUTH 버튼 줄 | ⑤ |",
           "| `lists` | GridLayout(1, 2): 왼쪽 목록 ⑥, 오른쪽 상세 ⑦ | ⑥ ⑦ |",
           "| `orderButtons` | FlowLayout(LEFT) | ⑧ |")
    L += p("- `createTitledBorder(\"발주할 품목\")`: 테두리 선 위에 제목을 쓴다. 패널을 하나 더 만들지 않고 묶음 이름을 붙이는 방법.")

    L += p("### 2-2. 이벤트 연결: 생성자 끝에 모아 둠")
    L += code(PP, r"// 품목 구분을 바꾸면", r"^\s+refresh\(\);")
    L += p("- **ItemListener**는 선택될 때와 풀릴 때 두 번 불린다. `getStateChange() == SELECTED`일 때만 처리한다.",
           "- **ListSelectionListener**는 마우스를 끄는 동안 여러 번 불린다. `getValueIsAdjusting()`이 끝났을 때 한 번만 처리한다.")

    L += p("### 2-3. 품목 콤보박스: 이름을 보여 주고 번호를 기억")
    L += code(PP, r"static class ItemOption")
    L += code(PP, r"void loadItems\(\)")
    L += p("- JComboBox는 들어 있는 객체의 `toString()`을 화면에 쓴다. `ItemOption`은 이름을 보여 주면서 DB 번호(`id`)도 들고 있다.",
           "- [메뉴]/[보드게임]에 따라 ④ `MenuDAO` 또는 ③ `GameDAO`에서 목록을 받는다 → 남의 DAO를 그대로 가져다 쓴다.")
    L += code(PP, r"void loadLastCost\(\)")
    L += code(PD, r"public int lastUnitCost\(")
    L += p("- 품목을 고르면 **직전 발주 단가**를 미리 채운다. 매번 단가를 외워 입력하지 않아도 된다.",
           "- `ORDER BY po_detail_id DESC LIMIT 1`: 가장 최근 상세 한 줄만.")

    L += p("### 2-4. 장바구니: DB가 아니라 리스트에 담는다")
    L += code(PP, r"void put\(\)")
    L += code(PP, r"void showCart\(\)")
    L += p("- [발주 요청] 전까지는 DB에 아무것도 안 쓴다. `cart`(DTO 리스트)에만 담는다.",
           "- 같은 품목·같은 단가면 줄을 늘리지 않고 수량만 합친다.",
           "- `showCart()`는 리스트를 처음부터 다시 표에 옮긴다 (`setRowCount(0)` 후 `addRow`). 담기·빼기·요청 뒤 모두 이것만 부르면 된다.")

    L += p("### 2-5. [발주 요청]: 트랜잭션")
    L += code(PP, r"void order\(\)")
    L += code(PD, r"public void save\(Integer staffId")
    L += p("트랜잭션 = **전부 저장되거나, 하나도 저장되지 않거나.**", "",
           "1. `setAutoCommit(false)`: 지금부터 쓰는 것은 아직 확정하지 않는다.",
           "2. `purchase_order`에 발주 1줄 INSERT. `RETURN_GENERATED_KEYS`로 DB가 새로 만든 발주 번호(`poId`)를 받아 온다.",
           "3. 그 번호로 `purchase_order_detail`에 품목마다 INSERT.",
           "4. 다 되면 `commit()`. 중간에 하나라도 실패하면 `rollback()` → 발주 1줄만 남는 일이 없다.",
           "5. `finally`에서 자동 커밋을 되돌리고 연결을 닫는다.")

    L += p("### 2-6. 발주 목록과 상세")
    L += code(PP, r"void loadOrders\(\)")
    L += code(PP, r"void showDetails\(\)")
    L += code(PD, r"public List<Object\[\]> findDetails\(")
    L += p("- 상세에는 메뉴 번호나 게임 번호 중 하나만 있다. `LEFT JOIN menu`, `LEFT JOIN game`을 둘 다 하고 `COALESCE(m.name, g.name)`로 **있는 쪽 이름**을 꺼낸다.",
           "- 버튼은 '요청' 상태 발주를 골랐을 때만 켠다 (`setEnabled(requested)`). 이미 입고·취소된 발주를 또 처리하지 못하게 화면에서 먼저 막는다.")

    L += p("### 2-7. [입고 처리]: 다른 사람 DAO까지 한 트랜잭션으로")
    L += code(PP, r"void receive\(\)")
    L += code(PD, r"public void receive\(int poId\)")
    L += code(MD, r"public void increaseStock\(Connection con")
    L += p("- 발주 상태를 '입고'로 바꾸고, 상세를 읽어 메뉴면 ④ `MenuDAO.increaseStock`, 보드게임이면 ③ `GameDAO.increaseStock`을 부른다.",
           "- 핵심은 **같은 `Connection con`을 넘기는 것**. 그래야 ③의 재고 증가까지 같은 트랜잭션에 들어가서, 하나라도 실패하면 전부 rollback 된다.",
           "- `WHERE … AND status = '요청'` + `executeUpdate() == 0`이면 예외: 화면에서 막았어도 DB에서 한 번 더 막는다 (두 창에서 동시에 눌러도 두 번 입고되지 않음).",
           "- `increaseStock`의 `sold_out = IF(stock = 0, 0, sold_out)`: 재고 0이라 품절이던 메뉴는 입고되면 품절이 자동으로 풀린다.")
    L += code(PD, r"public void cancel\(int poId\)")
    L += p("- [발주 취소]는 지우지 않고 상태만 '취소'로 바꾼다. 기록이 남아야 나중에 확인할 수 있다.")

    L += p("### 2-8. 정리", "",
           "| 쓴 것 | 어디에 | 왜 |", "|---|---|---|",
           "| GridLayout(2, 1) / (1, 2) | 위아래 반반 / 목록·상세 반반 | 같은 크기로 나누기 |",
           "| TitledBorder | 두 묶음 | 묶음에 제목 붙이기 |",
           "| `toString()`을 바꾼 클래스 | 품목 콤보 | 이름은 보여 주고 번호는 기억 |",
           "| `List<DTO>` 장바구니 | 발주할 품목 | 요청 전까지 DB에 안 씀 |",
           "| 트랜잭션 (`setAutoCommit(false)` → `commit` / `rollback`) | 발주 요청, 입고 처리 | 여러 SQL을 한 덩어리로 |",
           "| `RETURN_GENERATED_KEYS` | 발주 요청 | 새 발주 번호로 상세 저장 |",
           "| `Connection`을 인자로 넘기기 | 입고 → Menu/GameDAO | 남의 DAO도 같은 트랜잭션에 |",
           "| LEFT JOIN + COALESCE | 발주 상세 | 메뉴·게임 이름 중 있는 쪽 |")
    L += p("**스스로 확인:**", "",
           "1. 발주 요청 중 상세 INSERT가 실패하면 `purchase_order`에는 무엇이 남을까?",
           "2. `increaseStock(con, …)`에 `con`을 넘기지 않고 DAO가 새 연결을 열면 무엇이 달라질까?",
           "3. 입고 처리 SQL에 `AND status = '요청'`이 없으면 어떤 문제가 생길까?")

    # ------------------------------------------------------------ 3. 공유 코드
    L += p("---", "", "## 3. 다른 사람 화면이 쓰는 내 코드", "",
           "| 내 코드 | 하는 일 | 쓰는 화면 |", "|---|---|---|",
           f"| {at(TH, r'public static void apply')} `Theme.apply()` | 시작할 때 글꼴 16·색 한 번에 | {uses(r'Theme\.apply\(', (TH,))} |",
           f"| {at(TH, r'public static JPanel logoBar\(String logo, String sub, JComponent middle')} `Theme.logoBar()` | 맨 위 제목 줄 | {uses(r'Theme\.logoBar\(', (TH,))} |",
           f"| {at(TH, r'public static void card')} `Theme.card()` | 회색 테두리 묶음 | {uses(r'Theme\.card\(', (TH,))} |",
           f"| {at(TH, r'public static JButton big')} `Theme.big()` | 큰 글자 버튼 | {uses(r'Theme\.big\(', (TH,))} |",
           f"| {at(TH, r'T danger\(T b\)')} `Theme.danger()` | 빨간 버튼 | {uses(r'Theme\.danger\(', (TH,))} |",
           f"| {at(RF, r'interface Refreshable')} `Refreshable` | 화면 다시 읽기 약속 | {uses(r'implements .*Refreshable', (RF,))} |",
           f"| {at(MD, r'public List<MenuDTO> findByCategory')} `MenuDAO.findByCategory()` | 분류별 메뉴 | {uses(r'MenuDAO\(\)\.findByCategory', (MD,))} |",
           f"| {at(MD, r'public void decreaseStock')} `MenuDAO.decreaseStock()` | 주문 때 재고 빼기 (⑥ 주문 트랜잭션 안) | {uses(r'\.decreaseStock\(', (MD,))} |",
           f"| {at(MD, r'public void increaseStock')} `MenuDAO.increaseStock()` | 주문 취소·입고 때 재고 더하기 | {uses(r'menuDAO\.increaseStock\(', (MD,))} |")
    return "\n".join(L)


if __name__ == "__main__":
    text = doc4()
    if missing:
        print("소스에서 찾지 못한 코드가 있어 문서를 만들지 않았습니다:")
        for m in missing:
            print("  -", m)
        sys.exit(1)
    with open(os.path.join(OUT_DIR, "④박준영.md"), "w", encoding="utf-8") as f:
        f.write(text)
    print("④박준영.md 를 만들었습니다.")
