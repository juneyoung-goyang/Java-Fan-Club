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


def header(title, toc):
    commit = subprocess.run(["git", "-C", ROOT, "rev-parse", "--short", "HEAD"],
                            capture_output=True, text=True).stdout.strip()
    L = []
    L += p(f"# {title} — 화면은 이렇게 만들었다")
    L += p("이 문서는 \"이 화면이 어떻게 구현되어 있지?\"를 공부하기 위한 문서다.",
           "화면마다 **완성 화면 → 뼈대(레이아웃) → 데이터 채우기 → 버튼 동작** 순서로, 실제 코드를 잘라 와서 한 단계씩 설명한다.",
           "코드 위의 `파일 n~m줄`을 누르면 GitHub에서 그 부분이 열린다.")
    L += p(f"> 코드 조각은 `DICE-POS` 커밋 `{commit}` 기준이다. 코드를 고쳤으면 `python3 문서/화면설명/코드위치_만들기.py`로 다시 만든다.",
           ">",
           "> 바깥 틀(제목 줄·왼쪽 메뉴·가운데 CardLayout)과 `Refreshable`은 [④ 박준영 문서](④박준영.md)의 0번에 있다.")
    L += p("## 목차", "", *toc)
    return L


def anchor(title):
    a = title.strip().lower()
    a = re.sub(r"[^\w\- ]", "", a)
    return "#" + a.replace(" ", "-")


def toc(items):
    return [f"{i}. [{t}]({anchor(f'{i}. {t}')})" for i, t in items]


# =============================================================== ⑤ 서윤채
TS, TC = "table/TableStatusPanel.java", "table/TableCard.java"
EU, SU = "table/EndUsageDialog.java", "table/StartUsageDialog.java"
TSP, FSP = "table/TableSettingPanel.java", "table/FeeSettingPanel.java"
UD, CD, FD = "table/TableUsageDAO.java", "table/CafeTableDAO.java", "table/FeeSettingDAO.java"
FC = "common/FeeCalculator.java"


def doc5():
    t1 = "1. 테이블 현황 — TableStatusPanel"
    t2 = "2. 이용 시작 팝업 — StartUsageDialog"
    t3 = "3. 이용 종료 — EndUsageDialog"
    t4 = "4. 테이블 설정 — TableSettingPanel"
    t5 = "5. 이용 요금 설정 — FeeSettingPanel"
    t6 = "6. 다른 사람 화면이 쓰는 내 코드"
    L = header("⑤ 서윤채", toc([(n, t[3:]) for n, t in enumerate([t1, t2, t3, t4, t5, t6], 1)]))

    # ------------------------------------------------------------ 1
    L += p("---", "", f"## {t1}")
    L += p(img("⑤서윤채_1_테이블현황"))
    L += p("**한 줄 요약:** 룸마다 `TableCard`(직접 만든 JPanel)를 격자에 깔고, 카드를 고르면 오른쪽 칸 내용과 버튼 4개가 바뀐다.",
           "이용 중인 룸은 `table_usage`에서 `status = '이용중'`인 줄로 알아낸다.")

    L += p("### 1-1. 뼈대: CardLayout 안에 BorderLayout")
    L += code(TS, r"public TableStatusPanel\(\)", r'add\(main, "현황"\)')
    L += p("| 패널 | Layout | 그림 번호 |", "|---|---|---|",
           "| `TableStatusPanel` 자신 | **CardLayout**: \"현황\" ↔ \"결제\" 두 장 | — |",
           "| `main` \"현황\" | BorderLayout(12, 10) | — |",
           "| `top` → `legend` | BorderLayout → FlowLayout(LEFT) | ① ② |",
           "| `halves` | GridLayout(1, 2): 왼쪽 카드 격자, 오른쪽 내용 칸 **반반** | — |",
           "| `grid` | GridLayout(줄 수, 3): `refresh()`에서 룸 수에 맞춰 다시 정함 | ③ ④ |",
           "| `right` | BorderLayout: CENTER 내용 칸(`detailCard`), SOUTH 버튼 | ⑤ ⑥ ⑦ |",
           "| `buttons` | GridLayout(2, 2): 큰 버튼 4개 | ⑦ |")
    L += p("짚어 볼 점:", "",
           "- 화면 자신이 `super(new CardLayout())`이다. [결제하기]를 누르면 ② 송하안의 결제 화면을 \"결제\" 카드로 붙이고 `show`해서 **테이블 현황 전체를 덮는다** (3-3 참고).",
           "- `grid`를 `gridHolder`의 NORTH에 한 번 더 넣었다. GridLayout은 칸을 늘려 꽉 채우기 때문에, 룸이 적을 때 카드가 세로로 길쭉해지지 않게 하려는 것.",
           "- 범례 `chip()`: JLabel은 기본이 투명이라 `setOpaque(true)`를 해야 `setBackground` 색이 보인다.")

    L += p("### 1-2. 카드 한 장: TableCard extends JPanel")
    L += code(TC, r"public TableCard\(CafeTableDTO")
    L += p("- JPanel을 **상속해서** 카드 한 장을 클래스로 만들었다. 카드가 룸(`table`)과 이용 정보(`usage`)를 들고 있어서, 클릭됐을 때 어떤 룸인지 바로 안다.",
           "- 안쪽도 BorderLayout: NORTH 이름·정원(`head`), CENTER 정보 3줄(`info`, GridLayout(3, 1)).",
           "- 상태에 따라 배경색 3가지: 사용불가 `OFF` 회색 / 빈자리 `EMPTY` 초록 / 이용 중 `USING` 주황. 색은 `static final` 상수라 범례 `chip()`도 같은 색을 쓴다.")
    L += code(TC, r"public void setSelected\(boolean")
    L += p("- 고른 카드는 `LineBorder` 4px 테두리. `CompoundBorder`는 테두리 두 개(바깥 선 + 안쪽 여백)를 겹친다.")

    L += p("### 1-3. 데이터 채우기: refresh()")
    L += code(TS, r"public void refresh\(\)")
    L += code(UD, r"public List<TableUsageDTO> findActive\(\)")
    L += p("1. 룸 전체(`CafeTableDAO.findAll`)와 이용 중인 기록(`findActive`)을 읽는다.",
           "2. 이용 기록을 `HashMap<룸 번호, 이용>`에 넣는다 → 룸마다 `usingMap.get(번호)`로 바로 찾는다. 없으면 `null` = 빈자리.",
           "3. `grid.removeAll()` 후 카드를 **새로 만들어** 다시 붙인다. 카드마다 `MouseListener`를 달아 클릭하면 `select(card)`.",
           "4. 붙이고 뗀 뒤에는 `revalidate()`(배치 다시 계산) + `repaint()`(다시 그리기)를 꼭 부른다.",
           "5. 고르던 룸 번호(`selectedNo`)를 기억해 두었다가 새 카드에서 다시 선택 표시한다.")
    L += code(TS, r"TableCard makeCard\(")
    L += code(UD, r"public static int minutesUsed\(")
    L += p("- 이용 시간은 DB에 저장하지 않고 `Duration.between(입장, 지금)`으로 그때그때 계산한다. 이용료도 `FeeCalculator`로 매번 계산한다 (5-4 참고).")

    L += p("### 1-4. 1분마다 저절로 새로 고침: Thread")
    L += code(TS, r"void startRefreshThread\(\)")
    L += p("- 별도 스레드가 `sleep(60_000)`으로 1분씩 쉬었다가 `refresh()`를 부른다. 그래서 카드의 이용 시간·이용료가 계속 올라간다.",
           "- 화면은 **Swing 스레드(EDT)에서만** 바꿔야 한다. 그래서 바로 `refresh()`를 부르지 않고 `SwingUtilities.invokeLater(this::refresh)`로 EDT에 맡긴다.",
           "- `setDaemon(true)`: 창을 닫으면 이 스레드도 같이 끝난다.")

    L += p("### 1-5. 카드 고르기와 버튼 켜고 끄기")
    L += code(TS, r"void select\(TableCard card\)")
    L += code(TS, r"void updateButtons\(\)")
    L += p("- 빈자리면 [이용 시작]만, 이용 중이면 [이용 종료]·[요금 계산]만 켠다. 잘못된 버튼은 **처음부터 못 누르게** 한다.")

    L += p("### 1-6. 오른쪽 칸 바꾸기: showDetail() + rows()")
    L += code(TS, r"void showDetail\(String title")
    L += code(TS, r"JPanel rows\(String\.\.\. pairs\)")
    L += p("- 오른쪽 칸은 하나인데 내용은 요약·요금 계산·이용 종료 세 가지다. `detail.removeAll()` 후 새 패널을 붙이는 방식으로 바꿔 끼운다.",
           "- `rows(\"인원\", \"4명\", \"회원\", \"김민수\")`처럼 **가변 인자(`String...`)**로 제목·값을 번갈아 받아 GridLayout(0, 2) 두 칸 표로 만든다. `0`은 \"줄 수는 알아서\".")

    L += p("### 1-7. [요금 계산]: 같은 메뉴는 한 줄로")
    L += code(TS, r"void showFee\(\)")
    L += p("- 1인 요금 × 인원 = 이용료. 음식은 ⑥ `OrderDAO.findDetailsByUsage()`로 이 이용의 주문 상세를 받는다.",
           "- 같은 메뉴를 여러 번 주문했으면 `LinkedHashMap<메뉴 이름, [수량, 금액]>`에 더해서 한 줄로 합친다. `LinkedHashMap`이라 **넣은 순서대로** 나온다.",
           "- 이 버튼은 보여 주기만 하고 DB는 바꾸지 않는다.")

    L += p("### 1-8. 정리", "",
           "| 쓴 것 | 어디에 | 왜 |", "|---|---|---|",
           "| CardLayout (화면 자신) | 현황 ↔ 결제 | 결제 화면으로 전체를 덮기 |",
           "| GridLayout(1, 2) / (n, 3) / (2, 2) | 반반 / 카드 격자 / 버튼 | 같은 크기로 나누기 |",
           "| JPanel 상속 (`TableCard`) | 룸 카드 | 카드가 자기 룸 정보를 들고 있게 |",
           "| `removeAll` → `add` → `revalidate` / `repaint` | 카드 격자, 오른쪽 칸 | 내용을 통째로 바꾸기 |",
           "| `HashMap` | 룸 번호 → 이용 중 기록 | 룸마다 빨리 찾기 |",
           "| Thread + `invokeLater` | 1분 새로 고침 | 화면 변경은 EDT에서 |",
           "| 가변 인자 `String...` | `rows()` | 제목·값 쌍을 몇 개든 |",
           "| `LinkedHashMap` | 요금 계산 | 같은 메뉴 합치기, 순서 유지 |")
    L += p("**스스로 확인:**", "",
           "1. `refresh()`에서 `revalidate()`를 빼면 어떻게 보일까?",
           "2. 스레드 안에서 `refresh()`를 바로 부르지 않고 `invokeLater`를 쓰는 이유는?",
           "3. 카드를 클릭했을 때 어떤 룸인지 어떻게 알까?")

    # ------------------------------------------------------------ 2
    L += p("---", "", f"## {t2}")
    L += p(img("⑤서윤채_3_이용시작팝업"))
    L += p("**한 줄 요약:** 빈 룸에서 [이용 시작]을 누르면 뜨는 모달 팝업. 인원과 회원을 정하면 `table_usage`에 '이용중' 한 줄을 INSERT 한다.")

    L += p("### 2-1. 열고, 닫힐 때까지 기다리기")
    L += code(SU, r"public static boolean open\(")
    L += code(TS, r"void startUsage\(\)")
    L += p("- `APPLICATION_MODAL` 팝업은 `setVisible(true)`에서 **닫힐 때까지 멈춰 있다**. 그래서 다음 줄의 `d.started`는 팝업이 끝난 뒤의 결과다.",
           "- 입장했으면(`true`) 테이블 현황이 `refresh()` 한다.")

    L += p("### 2-2. 뼈대: GridLayout(0, 2) 폼")
    L += code(SU, r"StartUsageDialog\(Component parent", r"setContentPane\(root\)")
    L += p("| 패널 | Layout | 그림 번호 |", "|---|---|---|",
           "| `root` | BorderLayout: CENTER 폼, SOUTH 버튼 | — |",
           "| `form` | GridLayout(0, 2): 왼쪽 이름표, 오른쪽 입력 | ① |",
           "| `peopleRow` | FlowLayout(LEFT): [-] 2명 [+] | ② |",
           "| `searchRow` | FlowLayout(LEFT): 검색칸 + [회원 검색] | ③ |",
           "| `memberCombo` | JComboBox | ④ |",
           "| `buttons` | FlowLayout(RIGHT) | ⑤ |")

    L += p("### 2-3. 인원 [-] [+]: 1명 ~ 정원")
    L += code(SU, r"void setPeople\(int n\)")
    L += p("- `Math.max(1, Math.min(정원, n))`: n을 1과 정원 사이로 자른다.",
           "- 끝에 닿으면 그쪽 버튼을 끈다 → 정원을 넘는 입력을 **화면에서 먼저** 막는다.")

    L += p("### 2-4. 회원 검색과 콤보박스")
    L += code(SU, r"void searchMember\(\)")
    L += code(SU, r"static class MemberItem")
    L += p("- ② 송하안의 `MemberDAO.search()`로 이름 또는 전화번호 뒤 4자리를 찾는다.",
           "- 콤보에는 문자열 \"비회원\"과 `MemberItem`이 섞여 들어간다. 그래서 타입을 `JComboBox<Object>`로 했다.",
           "- 콤보는 `toString()`을 화면에 쓴다 → 전화번호 가운데를 `****`로 가려서 보여 준다.",
           "- 검색칸에서 Enter를 쳐도 검색된다: `JTextField.addActionListener`는 Enter에 불린다.")

    L += p("### 2-5. [이용 시작]: 검사 후 INSERT")
    L += code(SU, r"void start\(\)")
    L += code(UD, r"public void start\(int tableNo")
    L += p("- 고른 것이 `MemberItem`이면 회원 번호, \"비회원\"이면 `null` (`instanceof`로 구분).",
           "- 팝업이 떠 있는 사이 관리자가 사용불가로 바꿨거나 다른 직원이 먼저 입장시켰을 수 있다. 그래서 저장 직전에 DB에서 **한 번 더** 확인한다.",
           "- 입장 시각은 `NOW()`로 DB가 넣는다.")

    L += p("**스스로 확인:**", "",
           "1. 팝업이 모달이 아니면 `open()`은 무엇을 돌려줄까?",
           "2. `memberId`를 `int`가 아니라 `Integer`로 둔 이유는?")

    # ------------------------------------------------------------ 3
    L += p("---", "", f"## {t3}")
    L += p(img("⑤서윤채_2_이용종료"))
    L += p("**한 줄 요약:** [이용 종료]는 이용료·음식 금액·결제할 금액을 오른쪽 칸에 보여 주고, [결제하기]로 ② 송하안의 결제 화면을 연다. 이 단계에서는 DB를 바꾸지 않는다.")

    L += p("### 3-1. 팝업 클래스지만 내용만 떼어 쓴다")
    L += code(TS, r"void endUsage\(\)")
    L += p("- `EndUsageDialog`는 원래 JDialog다. 그런데 내용을 만드는 부분을 `static createContent()`로 따로 빼서, 테이블 현황은 **내용 패널만** 받아 오른쪽 칸에 붙인다.",
           "- 마지막 인자 `() -> showPayment(usageId)`는 [결제하기]를 눌렀을 때 할 일이다. **할 일을 `Runnable`로 넘겨서**, 팝업에서 쓸 때와 오른쪽 칸에서 쓸 때 동작을 다르게 했다.")
    L += code(EU, r"EndUsageDialog\(Component parent", r"setContentPane\(root\)")

    L += p("### 3-2. 뼈대와 금액 계산: createContent()")
    L += code(EU, r"public static JPanel createContent\(")
    L += p("| 패널 | Layout | 그림 번호 |", "|---|---|---|",
           "| `root` | BorderLayout(0, 14) | — |",
           "| `form` NORTH | GridLayout(0, 2): 입장 시각·이용 시간·인원·이용료·음식 금액 | ② |",
           "| `totalRow` CENTER | BorderLayout: WEST 제목, EAST 금액(28pt) | ③ |",
           "| `south` SOUTH | BorderLayout: NORTH 경고, CENTER [결제하기] | ④ |")
    L += p("- 이용료는 `FeeCalculator.perPerson(분) × 인원`, 음식 금액은 ⑥ `OrderDAO.totalByUsage()`.",
           "- `MatteBorder(2, 0, 0, 0, 색)`: **위쪽에만** 2px 선을 그어 합계 줄을 구분한다.",
           "- ③ 김은별의 `GameRentalDAO.rentingGames()`로 반납 안 한 게임이 있으면 빨간 경고를 쓰고 [결제하기]를 끈다. JLabel에 `<html>…<br>…</html>`을 쓰면 줄바꿈이 된다.")

    L += p("### 3-3. [결제하기]: CardLayout으로 결제 화면 덮기")
    L += code(TS, r"void showPayment\(int usageId\)")
    L += p("- ② `PaymentDialog.createPanel()`이 결제 화면 패널을 만들어 준다. 그것을 \"결제\"라는 이름으로 `add`하고 `show`하면 테이블 현황 전체가 결제 화면으로 바뀐다.",
           "- 결제가 끝나거나 취소되면 넘겨준 람다가 불린다 → \"현황\"으로 돌아가고 결제 패널을 `remove`한다. 결제했으면(`paid`) `refresh()`로 빈자리가 된 카드를 보여 준다.",
           "- `holder[0]` 배열: 람다 안에서는 바깥 지역 변수를 바꿀 수 없어서, 아직 만들어지지 않은 패널을 가리키려고 길이 1짜리 배열에 담았다.",
           f"- 실제로 '결제완료'로 바꾸는 것은 결제 트랜잭션 안에서 부르는 {at(UD, r'public void finish\(Connection con')} `TableUsageDAO.finish(con, …)`다.")

    L += p("**스스로 확인:**", "",
           "1. [이용 종료]를 눌렀다가 결제를 취소하면 `table_usage`는 어떤 상태일까?",
           "2. `createContent()`에 `Runnable onPay`를 넘기는 이유는?")

    # ------------------------------------------------------------ 4
    L += p("---", "", f"## {t4}")
    L += p(img("⑤서윤채_4_테이블설정"))
    L += p("**한 줄 요약:** 관리자 창에서 룸을 등록·수정·삭제한다. 이용 기록이 있는 룸은 지우지 않고 '사용불가'로 숨긴다.")

    L += p("### 4-1. 뼈대")
    L += code(TSP, r"public TableSettingPanel\(\)", r"add\(preview, BorderLayout.SOUTH\)")
    L += p("| 위치 | 패널 | Layout | 그림 번호 |", "|---|---|---|---|",
           "| CENTER | `JScrollPane(table)` | — | ① |",
           "| EAST | `right` \"룸 정보\" (TitledBorder) | BorderLayout, 내용은 NORTH에 | ② |",
           "| └ | `form` | GridLayout(0, 2) | ③ |",
           "| └ | `buttons` | GridLayout(2, 2) | ④ |",
           "| SOUTH | `preview` \"미리보기\" | GridLayout(0, 10): 한 줄에 10개 | ⑤ |")
    L += p("- 정원은 `JSpinner(SpinnerNumberModel(4, 1, 20, 1))`: 처음 4, 최소 1, 최대 20, 1씩. 숫자가 아닌 값은 아예 못 넣는다.")

    L += p("### 4-2. 표와 미리보기 채우기")
    L += code(TSP, r"public void refresh\(\)")
    L += code(TSP, r"void showPreview\(\)")
    L += code(UD, r"public int countByTable\(")
    L += p("- 룸마다 `countByTable()`로 이용 기록 수를 센다. 이 숫자로 [삭제]와 번호 변경을 막는다.",
           "- 미리보기는 이용 중인 룸 번호를 `HashSet`에 넣고 `contains()`로 색을 고른다. 삼항 연산자를 두 번 이어서 색 3가지를 고른다.")

    L += p("### 4-3. 줄 고르기 → 폼 채우기 (`filling` 깃발)")
    L += code(TSP, r"table.getSelectionModel\(\).addListSelectionListener", r"^\s+\}\);")
    L += code(TSP, r"void fillForm\(\)")
    L += p("- 체크박스를 코드로 바꿔도 ItemListener가 불린다. `filling` 깃발로 \"사람이 누른 것\"만 저장하게 했다 (④ 메뉴 관리와 같은 방법).")

    L += p("### 4-4. [추가]·[수정]: readForm()에서 검사")
    L += code(TSP, r"CafeTableDTO readForm\(int exceptNo\)")
    L += code(CD, r"public boolean isDuplicate\(")
    L += p("- `(table_no = ? OR table_name = ?) AND table_no <> ?`: 번호나 이름이 같은 룸을 세되, 수정할 때는 **자기 자신은 빼고** 센다. 추가할 때는 `-1`을 넘겨서 빼는 룸이 없다.")
    L += code(TSP, r"void edit\(\)")
    L += p("- 이용 기록이 있는 룸의 **번호**를 바꾸면 지난 기록이 가리키는 룸이 사라진다. 그래서 번호 변경만 막는다.")

    L += p("### 4-5. 사용가능 체크 · [삭제]")
    L += code(TSP, r"void changeActive\(boolean")
    L += code(TSP, r"void delete\(\)")
    L += p("- 지금 손님이 있는 룸은 사용불가로 못 바꾼다. 막을 때는 체크를 다시 켠다 (`filling`으로 감싸서).",
           "- 이용 기록이 있으면 DELETE 하지 않고 \"사용불가로 바꾸세요\"라고 안내한다. 사용불가 룸은 테이블 현황에서 회색 카드가 되고 고를 수 없다.")

    L += p("**스스로 확인:**", "",
           "1. `isDuplicate()`에서 `table_no <> ?`가 없으면 [수정] 때 무슨 일이 생길까?",
           "2. 이용 기록이 있는 룸을 지우는 대신 사용불가로 바꾸는 이유는?")

    # ------------------------------------------------------------ 5
    L += p("---", "", f"## {t5}")
    L += p(img("⑤서윤채_5_이용요금설정"))
    L += p("**한 줄 요약:** 요금은 고치지 않고 **새 줄을 추가**하는 방식이다. 적용 시작일이 지난 줄 중 가장 최근 것이 지금 요금이다.")

    L += p("### 5-1. 뼈대")
    L += code(FSP, r"public FeeSettingPanel\(\)", r"add\(left, BorderLayout.EAST\)")
    L += p("| 위치 | 패널 | Layout | 그림 번호 |", "|---|---|---|---|",
           "| CENTER | `JScrollPane(table)` | — | ① |",
           "| EAST | `left` \"요금 입력\" (TitledBorder) | BorderLayout | ② |",
           "| └ NORTH | `form` | GridLayout(0, 2) | ③ |",
           "| └ CENTER | `buttons` | GridLayout(1, 3) | ④ |",
           "| └ SOUTH | `exampleLabel` | JLabel | ⑤ |")
    L += p("- 적용 시작일 칸에는 처음부터 **내일 날짜**(`LocalDate.now().plusDays(1)`)를 넣어 둔다.")

    L += p("### 5-2. 상태 붙이기: 예정 / 적용 중 / 지난 요금")
    L += code(FSP, r"public void refresh\(\)")
    L += code(FD, r"public List<FeeSettingDTO> findAll\(\)")
    L += p("- DAO가 적용일 **최신순**으로 준다. 그래서 위에서부터 보면서",
           "  - 적용일이 오늘 뒤면 \"예정\"",
           "  - 오늘 이전 중 처음 만난 것이 \"적용 중\" (`currentFound` 깃발)",
           "  - 그 뒤는 모두 \"지난 요금\"")

    L += p("### 5-3. 지난 요금은 못 고치게")
    L += code(FSP, r"void updateButtons\(\)")
    L += code(FSP, r"void add\(\)")
    L += p("- 이미 적용된 요금을 고치면 지난 결제 금액과 요금표가 안 맞게 된다. 그래서 [수정]·[삭제]는 \"예정\" 줄에서만 켠다.",
           "- 버튼을 꺼도 `edit()`·`delete()` 안에서 한 번 더 검사한다 (화면 + 코드 두 겹).",
           "- 등록도 오늘보다 앞 날짜는 막는다.")
    L += code(FSP, r"FeeSettingDTO readForm\(int feeId\)")
    L += p("- `UIUtil.toInt()`·`toDate()`는 잘못된 값이면 예외 대신 `null`을 돌려준다. 그래서 `null`인지만 보면 된다.")

    L += p("### 5-4. 요금 계산 공식: FeeCalculator")
    L += code(FC, r"public static int perPerson\(int minutes\)")
    L += p("- `WHERE apply_date <= CURDATE() ORDER BY apply_date DESC LIMIT 1`: 오늘까지 시작된 요금 중 최신 한 줄 = 지금 요금.",
           "- 넘은 시간 `over`를 추가 단위로 **올림** 나눗셈: `(over + unit - 1) / unit`. 정수 나눗셈은 버림이라, `unit - 1`을 더해서 올림으로 만든다.",
           "  - 예: 기본 60분, 10분마다 500원, 75분 이용 → over 15 → (15 + 9) / 10 = 2단위 → 3,500 + 1,000 = 4,500원",
           f"- 오른쪽 아래 예시({at(FSP, r'void showExample\(')})도 같은 공식으로 \"130분이면 얼마\"를 보여 준다.")

    L += p("### 5-5. 정리 (4·5번 관리자 화면)", "",
           "| 쓴 것 | 어디에 | 왜 |", "|---|---|---|",
           "| BorderLayout + TitledBorder | 두 화면 | 표는 넓게, 입력은 오른쪽 |",
           "| GridLayout(0, 2) | 입력 폼 | 이름표·입력칸 두 칸 |",
           "| JSpinner | 정원 | 숫자만, 범위 안에서 |",
           "| `filling` 깃발 | 체크박스 | 코드가 바꿀 때 저장 안 되게 |",
           "| `<> ?` 로 자기 빼기 | 중복 검사 | 수정할 때 자기와 비교 안 하게 |",
           "| 지우지 않고 상태 바꾸기 | 룸 사용불가, 지난 요금 | 지난 기록 보존 |",
           "| 올림 나눗셈 | 요금 계산 | 10분 단위 올림 |")
    L += p("**스스로 확인:**", "",
           "1. 요금표에 \"예정\" 줄이 있고, 그 날짜가 되면 화면 코드를 하나도 안 바꿔도 새 요금이 적용된다. 왜일까?",
           "2. `(over + unit - 1) / unit`에서 `- 1`이 없으면 어떤 값이 틀릴까?")

    # ------------------------------------------------------------ 6
    L += p("---", "", f"## {t6}", "",
           "| 내 코드 | 하는 일 | 쓰는 화면 |", "|---|---|---|",
           f"| {at(FC, r'public static int perPerson')} `FeeCalculator.perPerson()` | 1인 이용료 | {uses(r'FeeCalculator\.(perPerson|total)\(', (FC, TS, EU))} |",
           f"| {at(UD, r'public static int minutesUsed')} `TableUsageDAO.minutesUsed()` | 이용 시간(분) | {uses(r'minutesUsed\(', (UD, TS, EU))} |",
           f"| {at(UD, r'public TableUsageDTO findActiveByTable')} `TableUsageDAO.findActiveByTable()` | 룸의 지금 이용 | {uses(r'findActiveByTable\(', (UD, TSP, SU))} |",
           f"| {at(UD, r'public void finish\(Connection')} `TableUsageDAO.finish()` | 결제 때 '결제완료' (결제 트랜잭션 안) | {uses(r'\.finish\(con', (UD,))} |",
           f"| {at(CD, r'public List<CafeTableDTO> findActive')} `CafeTableDAO.findActive()` | 사용가능 룸 | {uses(r'CafeTableDAO\(\)\.findActive|tableDAO\.findActive', (CD,))} |",
           f"| {at(EU, r'public static JPanel createContent')} `EndUsageDialog.createContent()` | 이용 종료 내용 | {uses(r'EndUsageDialog\.createContent', (EU,))} |")
    return "\n".join(L)


# =============================================================== ③ 김은별
GP, GD = "game/GamePanel.java", "game/GameDAO.java"
GRP, GRD = "game/GameRentalPanel.java", "game/GameRentalDAO.java"
KR, RD = "game/KioskRecommendPanel.java", "game/RecommendDAO.java"
KF, KS = "main/KioskFrame.java", "main/KioskScreen.java"


def doc3():
    t1 = "1. 게임 관리 — GamePanel"
    t2 = "2. 게임 대여·예약 — GameRentalPanel"
    t3 = "3. 키오스크 첫 화면 — KioskFrame"
    t4 = "4. 키오스크 게임 추천 — KioskRecommendPanel"
    t5 = "5. 다른 사람 화면이 쓰는 내 코드"
    L = header("③ 김은별", toc([(n, t[3:]) for n, t in enumerate([t1, t2, t3, t4, t5], 1)]))

    # ------------------------------------------------------------ 1
    L += p("---", "", f"## {t1}")
    L += p(img("③김은별_1_게임관리"))
    L += p("**한 줄 요약:** 검색칸에 글자를 칠 때마다 표를 다시 읽고, 오른쪽 폼으로 게임을 등록·수정·삭제·폐기한다.",
           "보유 수량은 폼에서 고칠 수 없다. ④ 발주 입고로만 늘고, [폐기 처리]로만 준다.")

    L += p("### 1-1. 뼈대")
    L += code(GP, r"public GamePanel\(\)", r"add\(right, BorderLayout.EAST\)")
    L += p("| 위치 | 패널 | Layout | 그림 번호 |", "|---|---|---|---|",
           "| NORTH | `top` 검색 줄 | FlowLayout(LEFT) | ① |",
           "| CENTER | `JScrollPane(table)` | — | ② |",
           "| EAST | `right` \"게임 정보\" (TitledBorder) | BorderLayout | ③ |",
           "| └ NORTH | `form` | GridLayout(0, 2) | ④ |",
           "| └ CENTER | `buttons` | GridLayout(2, 3): 버튼 5개 | ⑤ |",
           "| └ SOUTH | `stockNote` 안내 | JLabel | — |")
    L += p("짚어 볼 점:", "",
           "- 폼 한 칸에 컴포넌트를 여러 개 넣고 싶으면 **작은 패널로 묶어** 한 칸에 넣는다: 인원은 `playerPanel`(FlowLayout: 스피너 ~ 스피너 명), 난이도는 `diffPanel`(BorderLayout: 슬라이더 + ★).",
           "- 인원은 `JSpinner`, 난이도는 `JSlider(1, 5, 2)`(최소, 최대, 처음 값). 숫자를 직접 치지 않아서 잘못된 값이 들어올 일이 적다.",
           "- 표 칸 너비는 `getColumnModel().getColumn(i).setPreferredWidth()`로 배열 값대로 정했다.")

    L += p("### 1-2. 칠 때마다 검색: KeyListener")
    L += code(GP, r"searchField.addKeyListener", r"^\s+\}\);")
    L += code(GD, r"public List<GameDTO> search\(")
    L += p("- `keyReleased`: 키를 **뗄 때** 불린다. 그때는 글자가 이미 칸에 들어가 있어서 `getText()`가 방금 친 글자까지 포함한다.",
           "- `LIKE ?`에 `\"%\" + 검색어 + \"%\"`를 넣어 이름 **어딘가에** 검색어가 있으면 찾는다. 빈칸이면 `%%`라서 전부 나온다.")

    L += p("### 1-3. 표 채우기: 대여 중 수는 따로 센다")
    L += code(GP, r"public void refresh\(\)")
    L += code(GD, r"public Map<Integer, Integer> busyMap\(\)")
    L += p("- 게임 테이블에는 보유 수량(`stock`)만 있다. 지금 나가 있는 수는 `game_rental`에서 '대여중'·'호출'을 `GROUP BY game_id`로 센다.",
           "- 결과를 `Map<게임 번호, 대여 중 수>`로 받는다. 대여 기록이 없는 게임은 맵에 없으니 `getOrDefault(번호, 0)`.")

    L += p("### 1-4. 난이도 슬라이더 → ★ 글자")
    L += code(GP, r"public static String stars\(int n\)")
    L += p("- `\"★★★★★\".substring(0, n) + \"☆☆☆☆☆\".substring(n)`: 3이면 ★ 3개 + ☆ 2개.",
           "- 슬라이더의 `ChangeListener`가 움직일 때마다 ★ 글자를 바꾼다. `public static`이라 키오스크 추천 화면도 같이 쓴다.")

    L += p("### 1-5. [등록]·[수정]: readForm() 검사")
    L += code(GP, r"GameDTO readForm\(int gameId, int stock\)")
    L += code(GP, r"void add\(\)")
    L += p("- 새 게임은 보유 0개로 등록한다 (`readForm(0, 0)`). [수정]은 원래 보유 수량을 그대로 넘긴다 → 폼에서 수량이 바뀔 일이 없다.",
           "- [등록]은 처음엔 꺼져 있다. [새로 입력]을 눌러야 켜진다 → 표에서 고른 게임을 실수로 또 등록하지 않게.",
           "- 같은 이름은 `isNameTaken(이름, 제외할 번호)`로 막는다. 수정할 때는 자기 번호를 빼고 센다.")

    L += p("### 1-6. [삭제]·[폐기 처리]")
    L += code(GD, r"public boolean hasRecords\(int gameId\)")
    L += code(GP, r"void discard\(\)")
    L += code(GD, r"public void discard\(int gameId")
    L += p("- 대여·추천·발주 기록이 하나라도 있으면 삭제 대신 폐기 처리를 안내한다 (서브쿼리 3개를 더해서 센다).",
           "- 폐기 수량은 `JOptionPane.showInputDialog`로 받는다. [취소]를 누르면 `null`이 온다.",
           "- 폐기할 수 있는 수 = 보유 − 대여 중. 손님이 쓰고 있는 게임은 버릴 수 없다.",
           "- SQL의 `AND stock >= ?`: 수량이 모자라면 0줄이 바뀐다 → DB에서도 음수 재고를 한 번 더 막는다.")

    L += p("### 1-7. 정리", "",
           "| 쓴 것 | 어디에 | 왜 |", "|---|---|---|",
           "| KeyListener (`keyReleased`) | 검색칸 | 칠 때마다 다시 조회 |",
           "| `LIKE '%…%'` | 이름 검색 | 이름 일부로 찾기 |",
           "| JSpinner / JSlider + ChangeListener | 인원 / 난이도 | 숫자를 고르게 |",
           "| 작은 패널로 묶기 | 인원·난이도 칸 | 한 칸에 여러 컴포넌트 |",
           "| `GROUP BY` + `Map` | 대여 중 수 | 게임별 개수 한 번에 |",
           "| `JOptionPane.showInputDialog` | 폐기 수량 | 간단한 입력 |",
           "| 삭제 대신 폐기 | 기록 있는 게임 | 지난 기록 보존 |")
    L += p("**스스로 확인:**", "",
           "1. `keyPressed`로 바꾸면 검색 결과가 어떻게 달라질까?",
           "2. `busy.get(번호)` 대신 `getOrDefault(번호, 0)`을 쓴 이유는?",
           "3. 폼에 보유 수량 입력칸을 두지 않은 이유는?")

    # ------------------------------------------------------------ 2
    L += p("---", "", f"## {t2}")
    L += p(img("③김은별_2_게임대여예약"))
    L += p("**한 줄 요약:** 위에서 게임과 룸을 골라 [대여]하면, 남은 게 있으면 '대여중', 다 나가 있으면 '예약'으로 저장된다.",
           "반납하면 대기 1번 예약이 자동으로 '호출'이 되고, 직원이 갖다 주면 [전달 완료]로 '대여중'이 된다.")
    L += p("게임 대여 상태는 이렇게 바뀐다:", "",
           "```",
           "예약 ──(앞 사람 반납)──▶ 호출 ──[전달 완료]──▶ 대여중 ──[반납]──▶ 반납",
           "  └──────[예약 취소]──────┘",
           "```")

    L += p("### 2-1. 뼈대: 위아래 반반")
    L += code(GRP, r"public GameRentalPanel\(\)", r"add\(center, BorderLayout.CENTER\)")
    L += p("| 패널 | Layout | 그림 번호 |", "|---|---|---|",
           "| `top` | FlowLayout(LEFT): 게임 콤보, 테이블 콤보, [대여] | ① |",
           "| `center` | GridLayout(2, 1): 위·아래 같은 높이 | — |",
           "| `rentBox` \"대여 중 · 호출\" | BorderLayout: CENTER 표, SOUTH 버튼 | ③ ④ |",
           "| `waitBox` \"예약 대기\" | BorderLayout: CENTER 표, SOUTH 버튼 | ⑤ ⑥ |")

    L += p("### 2-2. 콤보박스: Item 클래스")
    L += code(GRP, r"static class Item")
    L += code(GRP, r"public void refresh\(\)")
    L += p("- 콤보에 보이는 글자는 \"스플렌더 (A-2)\"지만, 저장할 때 필요한 건 번호다. `Item`이 둘 다 들고 있고 `toString()`으로 글자만 보여 준다.",
           "- 게임 콤보에는 보유 1개 이상인 게임만, 테이블 콤보에는 지금 이용 중인 룸만 넣는다. 룸 이름은 ⑤ `CafeTableDAO`에서 `HashMap<번호, 이름>`으로 받아 붙인다.")

    L += p("### 2-3. [대여]: 대여인지 예약인지 DAO가 정한다")
    L += code(GRP, r"void rent\(\)")
    L += code(GRD, r"public int available\(Connection con")
    L += code(GRD, r"public int request\(int gameId")
    L += p("- 대여 가능 수 = 보유 − ('대여중' + '호출'). '호출'도 빼는 이유: 반납된 게임이 예약자에게 가기로 정해졌기 때문.",
           "- 1개 이상 남았으면 '대여중'(받은 시각 `NOW()`), 아니면 '예약'으로 INSERT. **SQL 문자열을 삼항 연산자로 고른다.**",
           "- `RETURN_GENERATED_KEYS`로 새 번호를 받아, 화면이 상태와 대기 순서를 다시 물어본다.")
    L += code(GRD, r"public int queuePosition\(int rentalId\)")
    L += p("- 대기 순서 = 같은 게임의 '예약' 중 **나보다 먼저(같거나 이른) 신청한** 줄 수. 같은 테이블을 두 번(a, b) 붙이는 **셀프 조인**이다.")

    L += p("### 2-4. [반납]: 반납 + 다음 예약 호출을 한 트랜잭션으로")
    L += code(GRD, r"public String returnGame\(int rentalId\)")
    L += p("1. 이 대여를 '반납'으로. `AND status = '대여중'` + `!= 1`이면 예외 → 이미 반납된 걸 또 반납하지 못한다.",
           "2. 무슨 게임이었는지 `game_id`를 읽는다.",
           "3. 같은 게임의 '예약' 중 **가장 먼저 신청한 한 줄**(`ORDER BY request_time LIMIT 1`)을 '호출'로 바꾼다.",
           "4. 둘 다 되면 `commit`, 하나라도 실패하면 `rollback`. 반납은 됐는데 호출이 안 되는 일이 없다.",
           "5. 호출한 룸 이름을 돌려주면 화면이 \"Room 4를 호출하세요!\"라고 띄운다. 그 룸의 키오스크는 3-4의 알림으로 안다.")
    L += code(GRP, r"void handOver\(\)")

    L += p("### 2-5. 5초마다 다시 읽기와 새 예약 알림: Swing Timer")
    L += code(GRP, r"// 5초마다 다시 읽는다", r"\}\)\.start\(\);")
    L += code(GRP, r"void checkNewReservations\(\)")
    L += p("- `javax.swing.Timer`는 정해진 간격마다 리스너를 **EDT에서** 불러 준다. 그래서 스레드와 달리 화면을 바로 바꿔도 된다.",
           "- `isShowing()`: 이 화면이 지금 보일 때만 표를 다시 읽는다.",
           "- 마지막으로 본 대여 번호(`lastSeenRentalId`)보다 큰 '예약'이 생기면 새 예약이다 → 키오스크에서 예약하면 카운터 POS에 알림이 뜬다.",
           "- `alerting` 깃발: 알림창이 떠 있는 동안 5초가 또 지나도 알림을 겹쳐 띄우지 않는다.")
    L += code(GRP, r"void loadTables\(\)")
    L += p("- 예약 표의 \"n번째\"는 `order.merge(게임, 1, Integer::sum)`으로 게임마다 1, 2, 3…을 센다 (신청 시각 순으로 받았기 때문).",
           "- 표를 다시 채우면 선택이 풀리므로, 고르던 줄 번호를 기억했다가 다시 선택한다.")

    L += p("### 2-6. 정리", "",
           "| 쓴 것 | 어디에 | 왜 |", "|---|---|---|",
           "| GridLayout(2, 1) + TitledBorder | 두 표 | 위아래 반반, 제목 |",
           "| `toString()`을 바꾼 `Item` | 콤보박스 | 글자는 보여 주고 번호는 기억 |",
           "| 상태 값('예약'·'호출'·'대여중'·'반납') | `game_rental.status` | 한 줄이 상태만 바뀌며 이동 |",
           "| 셀프 조인 | 대기 순서 | 같은 게임의 앞 사람 수 |",
           "| 트랜잭션 | 반납 | 반납 + 다음 호출을 한 덩어리로 |",
           "| `javax.swing.Timer` | 5초 갱신 | EDT에서 안전하게 반복 |")
    L += p("**스스로 확인:**", "",
           "1. 대여 가능 수를 셀 때 '호출'까지 빼지 않으면 어떤 일이 생길까?",
           "2. 반납 트랜잭션에서 3번(호출)이 실패하면 1번(반납)은 어떻게 될까?",
           "3. 여기서는 `Thread` 대신 `javax.swing.Timer`를 썼다. 어떤 점이 편할까?")

    # ------------------------------------------------------------ 3
    L += p("---", "", f"## {t3}")
    L += p(img("③김은별_3_키오스크첫화면"))
    L += p("**한 줄 요약:** 키오스크도 POS처럼 **JFrame + CardLayout** 틀이다. 첫 화면의 카드 3개를 누르면 추천·주문·현황 화면으로 바뀐다.",
           "세 화면은 `KioskScreen` interface를 구현해서, 틀은 화면 종류를 몰라도 `start()`·`stop()`만 부르면 된다.")

    L += p("### 3-1. 뼈대: 틀과 카드 4장")
    L += code(KF, r"public KioskFrame\(CafeTableDTO table\)", r"add\(center, BorderLayout.CENTER\)")
    L += p("| 위치 | 무엇 | 그림 번호 |", "|---|---|---|",
           "| NORTH | ④ `Theme.logoBar()` 제목 줄 + 오른쪽 `right`(FlowLayout(RIGHT): 룸 이름, [룸 변경], [처음으로]) | ① |",
           "| CENTER | `center` — CardLayout: \"메인\", \"추천\", \"주문\", \"현황\" | ② |")
    L += p("- 세 화면 객체는 창을 만들 때 **한 번만** 만들고, 카드로 바꿔 끼운다.",
           "- 각 화면 생성자에 `this`(키오스크 창)를 넘긴다 → 화면이 끝나면 `kiosk.showHome()`으로 첫 화면에 돌아올 수 있다.")

    L += p("### 3-2. 첫 화면과 서비스 카드")
    L += code(KF, r"JPanel makeHome\(\)")
    L += code(KF, r"JPanel serviceCard\(String image")
    L += p("- `cardRow`는 GridLayout(1, 3): 카드 3개를 같은 너비로.",
           "- 카드 하나는 BorderLayout: CENTER 그림, SOUTH 제목·설명(GridLayout(2, 1)).",
           "- 그림은 `getResource(\"/dicepos/images/game.png\")`로 **클래스 경로에서** 찾는다. 그래서 어느 폴더에서 실행해도 그림이 보인다. 못 찾으면(`null`) 빈 JLabel.",
           "- 그림을 `GridBagLayout` 패널에 넣은 이유: GridBagLayout은 하나만 넣으면 **가운데**에 둔다.",
           "- 버튼이 아니라 JPanel이라 `MouseListener`로 클릭을 받는다. 카드마다 열 화면 이름(`screen`)을 기억한다.")

    L += p("### 3-3. 화면 열고 닫기: KioskScreen interface")
    L += code(KS, r"public interface KioskScreen")
    L += code(KF, r"void open\(String screen\)")
    L += code(KF, r"public void showHome\(\)")
    L += p("- 입장 등록이 없는 룸이면 화면을 열지 않고 \"직원에게 요청\"을 안내한다. 이용 중인지는 ⑤ `findActiveByTable()`로 확인.",
           "- 열 때 `current.start(usage)`: 각 화면이 이 이용 정보(인원·회원)로 자기를 준비한다. 추천 화면은 인원을 입장 인원으로 맞추고, 이용 현황은 30초 스레드를 시작한다.",
           "- 닫을 때 `current.stop()`: 이용 현황의 스레드를 멈추는 등 정리. ④의 `Refreshable`과 같은 **다형성** 방식이다.")

    L += p("### 3-4. 5초마다 알림 확인")
    L += code(KF, r"void checkAlerts\(\)")
    L += p("- ⑥ `OrderDAO.findReady()`(조리완료 주문)와 `GameRentalDAO.findCalled()`(호출된 게임)를 5초마다 본다.",
           "- 이미 띄운 번호는 `HashSet`에 넣어 둔다. `Set.add()`는 **새로 들어갔을 때만 true** → 같은 알림을 두 번 띄우지 않는다.",
           "- 처음 보는 이용(`firstLook`)이면 이미 나와 있던 주문은 알림 없이 기억만 한다. 키오스크를 켜자마자 옛 알림이 쏟아지지 않게.")
    L += code(KF, r"void alert\(String title")
    L += p("- 직접 만든 모달 JDialog. `DO_NOTHING_ON_CLOSE`로 X를 막아서 손님이 [확인]을 눌러야만 닫힌다.")

    L += p("### 3-5. 창 닫기와 룸 변경은 관리자만")
    L += code(KF, r"setDefaultCloseOperation\(JFrame.DO_NOTHING_ON_CLOSE\)", r"^\s+\}\);")
    L += p("- 기본 닫기 동작을 끄고 `windowClosing`에서 관리자 비밀번호를 확인한 뒤 `System.exit(0)`. 손님이 키오스크를 끄지 못한다.",
           f"- [룸 변경]도 같은 `AuthDialog.confirmAdmin()`({at('common/AuthDialog.java', r'confirmAdmin')}) 뒤에 룸을 다시 고른다.")

    L += p("**스스로 확인:**", "",
           "1. 이용 현황 화면에서 [처음으로]를 눌렀을 때 30초 스레드는 누가, 어떻게 멈출까?",
           "2. `shownOrders`를 `List`로 바꾸면 무엇을 더 써야 할까?")

    # ------------------------------------------------------------ 4
    L += p("---", "", f"## {t4}")
    L += p(img("③김은별_4_키오스크게임추천"))
    L += p("**한 줄 요약:** 인원·난이도·시간·장르를 고르면 **SQL 조건 하나로** 맞는 게임을 찾아 카드로 보여 준다. 고르면 대여(재고 있음) 또는 예약(재고 없음)으로 신청된다.")

    L += p("### 4-1. 뼈대")
    L += code(KR, r"// 왼쪽 칸은 제목, 오른쪽 칸은 고르는 버튼", r"add\(south, BorderLayout.SOUTH\)")
    L += p("| 위치 | 패널 | Layout | 그림 번호 |", "|---|---|---|---|",
           "| NORTH | `north` 조건 묶음 | BorderLayout: NORTH 질문, CENTER 조건, EAST [추천받기] | ① |",
           "| └ CENTER | `conditions` | **GridBagLayout**: 왼쪽 제목, 오른쪽 고르는 줄 | ② |",
           "| └ EAST | `searchHolder` | GridBagLayout (버튼을 가운데에) | ③ |",
           "| CENTER | `resultHolder` → NORTH `resultGrid` | GridLayout(0, 3): 3개씩 | ④ ⑤ |",
           "| SOUTH | `south` | BorderLayout: 지난 추천 + [이전] 1/n [다음] | ⑥ |")
    L += p("- 조건 4줄을 `for`문으로 붙인다. 제목은 `gridx = 0`, 고르는 줄은 `gridx = 1` + `weightx = 1` + `fill = HORIZONTAL`(가로로 늘리기).",
           "- 키오스크는 손가락으로 누르니 버튼을 크게(`setPreferredSize`) 만들었다.")

    L += p("### 4-2. 조건 고르기: 토글 버튼과 Runnable")
    L += code(KR, r"void addToggle\(JPanel row")
    L += code(KR, r"JPanel timeRow = new JPanel", r"for \(String g : GamePanel.GENRES\)")
    L += p("- 같은 줄 버튼은 하나의 `ButtonGroup`에 넣어 **하나만** 눌리게 한다.",
           "- 버튼마다 \"눌렸을 때 할 일\"을 `Runnable` 람다로 넘긴다: `() -> maxMinutes = 30`. 그래서 버튼마다 리스너 클래스를 따로 만들 필요가 없다.",
           "- 인원 [-] [+]는 숨긴 `JSpinner`의 모델에 `getPreviousValue()`/`getNextValue()`를 물어본다. 범위(1~6) 끝이면 `null`이 와서 더 안 움직인다.")

    L += p("### 4-3. [추천받기]: SQL 한 줄로 거르기")
    L += code(KR, r"void recommend\(\)")
    L += code(GD, r"public List<GameDTO> recommend\(int people")
    L += p("| 조건 | SQL | 뜻 |", "|---|---|---|",
           "| 재고 | `stock >= 1` | 가게에 있는 게임 |",
           "| 인원 | `min_player <= ? AND max_player >= ?` | 우리 인원이 최소~최대 사이 |",
           "| 난이도 | `difficulty <= ?` | 고른 난이도 **이하** |",
           "| 시간 | `(? = 0 OR play_min <= ?)` | \"상관없음\"(0)이면 조건 없음 |",
           "| 장르 | `(? = '전체' OR genre = ?)` | \"전체\"면 조건 없음 |")
    L += p("- `(? = 0 OR …)` 모양은 ④ 메뉴 관리의 `(? = '전체' OR …)`와 같은 방법: 값 하나를 두 번 넣어서 **조건을 켜고 끈다**.",
           "- 추천한 게임은 `recommend` 테이블에 전부 기록한다 (`chosen = 0`). 나중에 고르면 1로 바꾼다 → 많이 추천된 게임·실제로 고른 비율을 셀 수 있다.")

    L += p("### 4-4. 결과 카드와 페이지")
    L += code(KR, r"void showPage\(int newPage\)")
    L += code(KR, r"JPanel makeCard\(GameDTO g, int available\)")
    L += p("- 한 페이지 6개: `i`가 `page * 6`부터 `(page + 1) * 6` 전까지. 전체 페이지 수는 올림 나눗셈 `(개수 + 5) / 6`.",
           "- 카드 색과 글자가 재고에 따라 다르다: 있으면 초록 \"현재 재고 n개\", 없으면 주황 \"(예약 가능)\".",
           "- 재고가 없으면 [이 게임 할래요]를 누를 때 먼저 \"예약하시겠습니까?\"를 묻는다.")

    L += p("### 4-5. [이 게임 할래요]: 직원 화면과 같은 DAO")
    L += code(KR, r"void choose\(GameDTO g\)")
    L += p("- 2번 직원 화면과 **같은 `GameRentalDAO.request()`**를 쓴다. 손님이 키오스크에서 하든 직원이 POS에서 하든 같은 규칙으로 저장된다.",
           "- 끝나면 `kiosk.showHome()`으로 첫 화면에 돌아간다. 예약이면 직원 POS의 5초 Timer가 알아채고 알림을 띄운다 (2-5).")

    L += p("### 4-6. 정리", "",
           "| 쓴 것 | 어디에 | 왜 |", "|---|---|---|",
           "| GridBagLayout | 조건 4줄 | 제목은 좁게, 버튼 줄은 넓게 |",
           "| JToggleButton + ButtonGroup | 시간·장르 | 하나만 고르기 |",
           "| `Runnable` 람다 넘기기 | `addToggle()` | 버튼마다 할 일을 다르게 |",
           "| `(? = 값 OR 조건)` | 추천 SQL | 조건 켜고 끄기 |",
           "| 페이지 나누기 | 결과 | 6개씩, 이전·다음 |",
           "| 같은 DAO 재사용 | 키오스크·POS 대여 | 같은 규칙 |",
           "| `KioskScreen` 구현 | `start()` | 입장 인원·회원으로 준비 |")
    L += p("**스스로 확인:**", "",
           "1. 장르 SQL을 `genre = ?` 하나로만 쓰면 \"전체\"를 고를 때 어떻게 될까?",
           "2. 결과가 8개면 페이지는 몇 개이고, 2페이지에는 몇 개가 보일까?",
           "3. 키오스크에서 예약하면 직원 POS는 어떻게 알게 될까?")

    # ------------------------------------------------------------ 5
    L += p("---", "", f"## {t5}", "",
           "| 내 코드 | 하는 일 | 쓰는 화면 |", "|---|---|---|",
           f"| {at(GD, r'public List<GameDTO> findAll')} `GameDAO.findAll()` | 게임 목록 | {uses(r'GameDAO\(\)\.findAll', (GD, GRP))} |",
           f"| {at(GD, r'public void increaseStock')} `GameDAO.increaseStock()` | 입고 때 보유 수량 더하기 (④ 입고 트랜잭션 안) | {uses(r'gameDAO\.increaseStock\(|GameDAO\(\)\.increaseStock\(', (GD,))} |",
           f"| {at(GD, r'public void cancelReservations')} `GameDAO.cancelReservations()` | 결제 때 남은 예약 취소 (② 결제 트랜잭션 안) | {uses(r'cancelReservations\(', (GD,))} |",
           f"| {at(GRD, r'public List<String> rentingGames')} `GameRentalDAO.rentingGames()` | 반납 안 한 게임 | {uses(r'rentingGames\(', (GRD,))} |",
           f"| {at(GRD, r'public List<Object\[\]> findCalled')} `GameRentalDAO.findCalled()` | 호출된 게임 (키오스크 알림) | {uses(r'findCalled\(', (GRD,))} |",
           f"| {at(GP, r'public static String stars')} `GamePanel.stars()` | 난이도 ★ 글자 | {uses(r'GamePanel\.stars\(', (GP,))} |",
           f"| {at(KS, r'public interface KioskScreen')} `KioskScreen` | 키오스크 화면 약속 | {uses(r'implements .*KioskScreen', (KS,))} |")
    return "\n".join(L)


# =============================================================== ⑥ 김하진
OP, OD = "order/OrderPanel.java", "order/OrderDAO.java"
KO, KST = "order/KioskOrderPanel.java", "order/KioskStatusPanel.java"
MC, NP, ON = "order/MenuCard.java", "order/NumberPadDialog.java", "order/OrderNo.java"


def doc6():
    t1 = "1. 손님 주문받기 — OrderPanel"
    t2 = "2. 전체 주문 내역 — OrderPanel 두 번째 카드"
    t3 = "3. 키오스크 주문 — KioskOrderPanel"
    t4 = "4. 키오스크 이용 현황 — KioskStatusPanel"
    t5 = "5. 다른 사람 화면이 쓰는 내 코드"
    L = header("⑥ 김하진", toc([(n, t[3:]) for n, t in enumerate([t1, t2, t3, t4, t5], 1)]))

    # ------------------------------------------------------------ 1
    L += p("---", "", f"## {t1}")
    L += p(img("⑥김하진_1_손님주문받기"))
    L += p("**한 줄 요약:** 위에서 이용 중인 룸을 고르고, 가운데 메뉴 버튼을 누르면 오른쪽 아래 \"주문할 메뉴\"에 담긴다.",
           "[주문]을 누르면 주문 1건 + 상세 n건 + 재고 감소가 **한 트랜잭션**으로 저장되고, 오른쪽 위 \"주문 내역\"에 나타난다.")

    L += p("### 1-1. 뼈대: 화면 안에 카드 두 장")
    L += code(OP, r'// "주문" 화면 = 위 \+ 메뉴 \+ 오른쪽', r"add\(viewHolder, BorderLayout.CENTER\)")
    L += p(f"생성자가 180줄이 넘어서 마지막에 조립하는 부분만 잘라 왔다. 각 패널을 만드는 코드는 {link(OP, find(OP, r'public OrderPanel\(\)'), find(OP, r'add\(viewHolder, BorderLayout.CENTER\)'))}에 있다.")
    L += p("| 패널 | Layout | 그림 번호 |", "|---|---|---|",
           "| `viewHolder` | **CardLayout**: \"주문\" ↔ \"전체\"(2번 화면) | — |",
           "| `orderView` | BorderLayout: NORTH 룸 고르기, CENTER 메뉴, EAST 오른쪽 | — |",
           "| `top` | FlowLayout(LEFT): \"이용 중인 테이블\" + 콤보 + [새로 고침] | ① |",
           "| `menuArea` | BorderLayout: NORTH 분류 탭, CENTER 메뉴 버튼, SOUTH 페이지 | ② ③ |",
           "| `menuButtons` | GridLayout(0, 3): 한 줄에 3개 | ③ |",
           "| `right` | GridLayout(2, 1): 위 주문 내역, 아래 주문할 메뉴 | ④ ⑤ |")
    L += p("- `right.setPreferredSize(new Dimension(560, 0))`: BorderLayout의 EAST는 **너비만** 정해 주면 높이는 알아서 꽉 찬다. 그래서 높이는 0으로 둬도 된다.")

    L += p("### 1-2. 메뉴 버튼: 리스너 하나로 전부")
    L += code(OP, r"final Map<JButton, MenuDTO> buttonMenu", r"^\s+\};")
    L += code(OP, r"void loadMenuButtons\(\)")
    L += p("- 메뉴 수는 분류마다 다르다. 버튼마다 리스너를 따로 만들지 않고 **`menuListener` 하나**를 모든 버튼에 단다.",
           "- 어떤 버튼이 눌렸는지는 `e.getSource()`로 알고, `HashMap<버튼, 메뉴>`에서 그 버튼의 메뉴를 꺼낸다.",
           "- 버튼 글자에 `<html><center>…<br>…</center></html>`을 써서 이름·가격·재고를 여러 줄로 보여 준다.",
           "- 품절이면 `setEnabled(false)` → ④ 관리자 창에서 품절로 바꾸면 여기 버튼이 꺼진다 (④ 시연 6단계).",
           "- 메뉴 목록은 ④ `MenuDAO.findByCategory()`를 그대로 쓴다.")

    L += p("### 1-3. 페이지 크기를 화면 높이에 맞추기: ComponentListener")
    L += code(OP, r"menuHolder.addComponentListener", r"^\s+\}\);")
    L += p("- 창 크기가 바뀌면 `componentResized`가 불린다. 메뉴 칸 높이에 버튼(96px)이 몇 줄 들어가는지 계산해서 `pageSize = 줄 수 × 3`.",
           "- 그래서 큰 모니터에서는 한 페이지에 더 많이, 작은 화면에서는 적게 보인다.",
           "- 페이지 수 = `(메뉴 수 + pageSize - 1) / pageSize` (올림), 한 페이지 메뉴 = `subList(page × pageSize, …)`.")

    L += p("### 1-4. 주문할 메뉴에 담기")
    L += code(OP, r"void addPending\(MenuDTO m\)")
    L += code(OP, r"void showPendingTotal\(\)")
    L += p("- 담는 목록(`pendingModel`)은 아직 DB에 없다. [주문]을 눌러야 저장된다.",
           "- 같은 메뉴가 이미 있으면 줄을 늘리지 않고 수량만 +1.",
           "- 표는 매번 `setRowCount(0)` 후 처음부터 다시 채우고, 수량·금액 합계도 같이 센다. `String.format(\"%,d\", 금액)`은 1,000처럼 쉼표를 넣는다.",
           "- 아래 합계줄(`sumBar`)은 GridLayout(1, 3) 패널을 표 SOUTH에 붙여서 만들었다.")

    L += p("### 1-5. [주문]: 트랜잭션 하나로 저장")
    L += code(OP, r"void order\(\)")
    L += code(OD, r"public void saveOrder\(int usageId")
    L += p("1. `checkUsing()`: 그사이 결제가 끝난 룸이면 예외 → 주문을 넣지 않는다.",
           "2. `orders`에 주문 1줄 INSERT (합계는 일단 0). `RETURN_GENERATED_KEYS`로 새 주문 번호.",
           "3. 담은 메뉴마다 `order_detail` INSERT. 단가는 화면 값이 아니라 `INSERT … SELECT price FROM menu`로 **DB의 지금 가격**을 넣는다.",
           "4. 같은 `con`으로 ④ `MenuDAO.decreaseStock()` → 재고 감소도 같은 트랜잭션. 재고가 모자라면 예외 → 전부 rollback.",
           "5. `updateOrderTotal()`: 합계 = 상세 소계의 `SUM`. 마지막에 `commit`.")
    L += code("menu/MenuDAO.java", r"public void decreaseStock\(Connection con")
    L += p("- `AND stock >= ?` + 바뀐 줄이 0이면 예외: 두 직원이 동시에 마지막 하나를 주문해도 재고가 음수가 되지 않는다.",
           "- 재고가 0이 되면 `sold_out`을 1로 바꿔 자동 품절.")

    L += p("### 1-6. 주문 내역: 같은 주문은 같은 색으로 묶기")
    L += code(OP, r"void loadHistory\(\)")
    L += code(OP, r"class OrderGroupRenderer")
    L += code(ON, r"public static String of\(")
    L += p("- 한 주문에 메뉴가 여러 줄이라, 주문 번호가 바뀔 때마다 `group`을 1 올려서 짝수·홀수 묶음 색을 번갈아 칠한다.",
           "- 같은 주문의 두 번째 줄부터는 주문 번호 칸을 비운다 (`setText(\"\")`).",
           "- 주문 번호는 저장하지 않고 보여 줄 때 만든다: POS 주문 `A-001`, 키오스크 주문 `B-001`.")

    L += p("### 1-7. 수량 바꾸기: [+] [-], 두 번 누르면 키패드")
    L += code(OP, r"void changeBy\(int diff\)")
    L += code(OP, r"void changeByPad\(\)")
    L += code(OD, r"public void changeQty\(int orderDetailId")
    L += p("- 1개에서 [-]를 누르면 수량 0 → 그 메뉴 주문 취소(`cancelOne`).",
           "- 줄을 두 번 누르면(`getClickCount() == 2`) 숫자 키패드 팝업으로 수량을 바로 입력한다.",
           "- DAO는 원래 수량과의 차이(`diff`)만큼 재고를 빼거나 더하고, 상세 수량·소계와 주문 합계를 같이 고친다. 전부 한 트랜잭션.")
    L += code(NP, r"void press\(String key\)")
    L += p("- 키패드 버튼 12개는 GridLayout(4, 3). 버튼 리스너는 `e.getActionCommand()`(버튼 글자)로 어떤 키인지 안다.",
           "- 세 자리까지만, 맨 앞 0은 바꿔 쓴다. [확인]이면 숫자를 `result`에 넣고 닫는다 (모달이라 `ask()`가 그 값을 돌려준다).")

    L += p("### 1-8. 정리", "",
           "| 쓴 것 | 어디에 | 왜 |", "|---|---|---|",
           "| CardLayout | 주문 ↔ 전체 주문 내역 | 한 화면 안에서 바꿔 끼우기 |",
           "| 리스너 하나 + `HashMap<버튼, 메뉴>` | 메뉴 버튼 | 버튼 수가 달라도 같은 코드 |",
           "| ComponentListener | 메뉴 칸 | 화면 높이에 맞춰 페이지 크기 |",
           "| `DefaultListModel<CartItem>` | 주문할 메뉴 | 저장 전 목록 |",
           "| 트랜잭션 + `Connection` 넘기기 | 주문·수량 변경·취소 | 주문·상세·재고를 한 덩어리로 |",
           "| `INSERT … SELECT` | 주문 상세 | DB의 지금 가격으로 저장 |",
           "| 셀 렌더러 | 주문 내역 | 같은 주문끼리 같은 색 |",
           "| 직접 만든 모달 JDialog | 숫자 키패드 | 터치로 수량 입력 |")
    L += p("**스스로 확인:**", "",
           "1. 메뉴 버튼이 30개일 때 리스너 객체는 몇 개일까?",
           "2. 주문 저장 중 두 번째 메뉴의 재고가 모자라면, 첫 번째 메뉴의 상세와 재고는 어떻게 될까?",
           "3. 상세에 화면에 보이던 가격 대신 `SELECT price FROM menu`를 쓰는 이유는?")

    # ------------------------------------------------------------ 2
    L += p("---", "", f"## {t2}")
    L += p(img("⑥김하진_2_전체주문내역"))
    L += p("**한 줄 요약:** 오늘 모든 룸의 주문을 한 표로 보고, 조리가 끝난 주문을 골라 [호출]하면 '조리완료'가 되어 손님 키오스크에 알림이 간다.")

    L += p("### 2-1. 들어오는 길: 맨 위 [조리중 주문 n건]")
    L += code(FR, r"void countCooking\(\)")
    L += p(f"- ④ `PosMainFrame`이 5초마다 `OrderDAO.countCooking()`을 불러 버튼 글자를 바꾸고, 1건 이상이면 빨갛게 칠한다. 누르면 주문 화면을 열고 `showAllOrders()` ({at(FR, r'void openAllOrders')}).")

    L += p("### 2-2. 뼈대")
    L += code(OP, r"JPanel makeAllView\(\)")
    L += p("| 패널 | Layout | 그림 번호 |", "|---|---|---|",
           "| `p` | BorderLayout: NORTH 머리줄, CENTER 표 | — |",
           "| `head` | BorderLayout: WEST [호출], CENTER 제목, EAST [돌아가기] | ① |",
           "| `body` | JScrollPane(allTable) | ② |")
    L += p("- 렌더러: '조리중' 줄은 주황 바탕 + 굵은 글씨, 상태 칸은 빨간 글씨. 렌더러 안에서 `allRows.get(row)`로 그 줄의 상태를 본다.",
           "- [돌아가기]는 `views.show(viewHolder, \"주문\")`로 1번 화면 카드로 돌아간다.")

    L += p("### 2-3. 데이터: 주문 하나를 한 줄로 — GROUP_CONCAT")
    L += code(OD, r"public List<Object\[\]> findToday\(\)")
    L += p("- 주문·이용·룸·상세·메뉴 5개 테이블을 JOIN 한다.",
           "- 주문 하나에 상세가 여러 줄이라 `GROUP BY o.order_id`로 묶고, 메뉴 이름은 `GROUP_CONCAT(CONCAT(이름, ' x', 수량) SEPARATOR ', ')`로 \"김밥 x1, 돈가스 x2\"처럼 **한 칸에 이어 붙인다**.",
           "- `ORDER BY (o.status = '조리중') DESC`: 비교식은 참이면 1이라, 조리중이 맨 위로 온다.")
    L += code(OP, r"// 전체 주문 내역을 보고 있으면 5초마다 다시 읽는다", r"\}\)\.start\(\);")
    L += p("- 이 화면을 보고 있을 때만(`showingAll && isShowing()`) 5초마다 다시 읽어서 키오스크 주문이 바로 보인다.")

    L += p("### 2-4. [호출 (조리완료)]")
    L += code(OP, r"void callSelected\(\)")
    L += code(OD, r"public void markReady\(int orderId\)")
    L += p("- 화면에서 '조리중'이 아니면 막고, SQL에서도 `AND status = '조리중'`으로 한 번 더 막는다. 두 직원이 동시에 눌러도 한 번만 바뀐다.",
           "- 키오스크는 5초마다 `findReady()`로 '조리완료' 주문을 찾아 \"주문하신 음식이 나왔습니다\" 알림을 띄운다 (③ `KioskFrame.checkAlerts`).")

    L += p("**스스로 확인:**", "",
           "1. `GROUP_CONCAT` 없이 조회하면 표에 줄이 어떻게 나올까?",
           "2. '조리중'인 주문이 맨 위에 오게 하는 SQL 부분은?")

    # ------------------------------------------------------------ 3
    L += p("---", "", f"## {t3}")
    L += p(img("⑥김하진_3_키오스크주문"))
    L += p("**한 줄 요약:** 손님용 주문 화면. 메뉴 카드를 누르면 오른쪽 장바구니에 담기고, [주문하기]를 누르면 직원 주문과 **같은 `OrderDAO.saveOrder()`**로 저장된다 (경로만 '키오스크').")

    L += p("### 3-1. 뼈대")
    L += code(KO, r"public KioskOrderPanel\(KioskFrame kiosk\)", r"add\(cartBox, BorderLayout.EAST\)")
    L += p("| 패널 | Layout | 그림 번호 |", "|---|---|---|",
           "| 화면 전체 | BorderLayout: CENTER 메뉴, EAST 장바구니 | — |",
           "| `menuArea` | BorderLayout: NORTH 분류 탭, CENTER 카드, SOUTH 페이지 | ① ② |",
           "| `cardGrid` | GridLayout(0, 3) | ② |",
           "| `cartBox` | BorderLayout: NORTH 제목, CENTER 장바구니 줄들, SOUTH 합계·[주문하기] | ③ ④ |",
           "| `cartRows` | GridLayout(0, 1): 한 줄에 메뉴 하나 | ③ |")
    L += p("- 장바구니는 JTable이 아니라 **줄마다 패널**(`cartRow()`)이다. 줄 안에 [-] [+] [X] 버튼을 넣기 위해서.",
           "- 칸 너비를 맞추려고 `setPreferredSize`로 이름·수량·금액 너비를 정하고, 머리줄도 같은 `cartRow()`로 만들어 `setColumnHeaderView()`로 스크롤 위에 고정했다.")

    L += p("### 3-2. 메뉴 카드: MenuCard extends JPanel")
    L += code(MC, r"public MenuCard\(MenuDTO menu\)")
    L += code(KO, r"void loadCards\(\)")
    L += p("- 카드는 버튼이 아니라 JPanel이라 `MouseListener`로 클릭을 받는다. 품절 카드에는 리스너를 **아예 달지 않아서** 눌러도 아무 일이 없다.",
           "- 페이지 나누기·화면 높이 맞추기는 1번 직원 화면과 같은 방법이다.")

    L += p("### 3-3. 장바구니: List<CartItem>")
    L += code(KO, r"void addToCart\(MenuDTO m\)")
    L += code(KO, r"void showCart\(\)")
    L += p("- 같은 메뉴는 수량만 +1, 재고보다 많이 담으려 하면 막는다.",
           "- `showCart()`는 줄 패널을 전부 지우고 다시 만든다. 줄마다 [-] [+] [X] 리스너가 그 줄의 `item`을 기억한다 (람다가 바깥 변수 `item`을 잡아 둔다).",
           "- 장바구니가 비면 안내 문구를 보여 주고 [주문하기]·[전체 삭제]를 끈다.")

    L += p("### 3-4. [주문하기]")
    L += code(KO, r"void order\(\)")
    L += p("- `JOptionPane.showConfirmDialog(… YES_NO_OPTION)`으로 장바구니 내용을 한 번 더 보여 주고 묻는다. 줄 글자는 `CartItem.toString()`.",
           "- 저장은 1-5와 같은 트랜잭션. 직원 번호 없음(`null`), 경로 \"키오스크\".",
           "- 끝나면 `kiosk.showHome()`. 직원 POS 맨 위 [조리중 주문 n건]이 5초 안에 늘어난다.")
    L += code(KO, r"public void start\(TableUsageDTO usage\)")
    L += p("- ③ `KioskScreen`의 `start()`: 화면을 열 때마다 장바구니를 비우고 메뉴를 다시 읽는다. `stop()`도 장바구니를 비운다.")

    L += p("**스스로 확인:**", "",
           "1. 품절 메뉴 카드를 눌러도 장바구니에 안 담기는 이유는 코드의 어디에 있을까?",
           "2. 직원 주문과 키오스크 주문은 DB에서 무엇으로 구분될까?")

    # ------------------------------------------------------------ 4
    L += p("---", "", f"## {t4}")
    L += p(img("⑥김하진_4_키오스크이용현황"))
    L += p("**한 줄 요약:** 손님이 지금까지의 이용 시간·예상 요금·주문 내역을 본다. 화면이 열려 있는 동안 스레드가 30초마다 다시 계산한다.")

    L += p("### 4-1. 뼈대: 탭 두 개")
    L += code(KST, r"public KioskStatusPanel\(KioskFrame kiosk\)")
    L += p("| 패널 | Layout | 그림 번호 |", "|---|---|---|",
           "| `tabs` | **JTabbedPane**: \"이용 정보\" / \"주문 정보\" | ① |",
           "| `info` | GridLayout(0, 1): 한 줄씩 | ② |",
           "| 한 줄 `row` | GridLayout(1, 2): 회색 제목 칸 + 흰 값 칸 | ② |",
           "| `orderScroll` | JTable | ③ |")
    L += code(KST, r"JPanel centered\(java.awt.Component c\)")
    L += p("- 표를 가운데 70% 너비로 두려고 GridBagLayout에 칸 3개를 만들고 `weightx`를 0.15 / 0.7 / 0.15로 줬다. GridBag은 남는 너비를 weightx **비율로** 나눈다.",
           "- 칸 사이 회색 선은 바탕을 회색(`GRID`)으로 칠하고 칸 사이 간격을 1px 두어서 만든 것이다.")

    L += p("### 4-2. 30초마다 다시 계산: start() / stop()")
    L += code(KST, r"public void start\(TableUsageDTO usage\)")
    L += code(KST, r"public void stop\(\)")
    L += p("- 열 때 바로 한 번 `update()`, 그다음 스레드가 30초마다 `invokeLater(this::update)`.",
           "- [처음으로]를 누르면 ③ `KioskFrame.showHome()`이 `stop()`을 부르고, `interrupt()`가 `sleep` 중인 스레드를 깨워 `InterruptedException` → `return`으로 끝난다.",
           "- 다시 열 때 `start()` 안에서도 먼저 `stop()`을 불러 스레드가 두 개 돌지 않게 한다.")

    L += p("### 4-3. 계산: 다른 팀원 코드를 모아 쓴다")
    L += code(KST, r"void update\(\)")
    L += p("| 값 | 누구 코드 |", "|---|---|",
           "| 이용 시간 | ⑤ `TableUsageDAO.minutesUsed()` |",
           "| 1인 요금 | ⑤ `FeeCalculator.perPerson()` |",
           "| 음식 금액 | ⑥ `OrderDAO.totalByUsage()` |",
           "| 주문 표 | ⑥ `OrderDAO.findLinesByUsage()` |")
    L += p("- 그사이 결제가 끝났으면('이용중'이 아니면) 첫 화면으로 돌아간다.",
           "- 30초마다 확인하므로 실패해도 오류창 대신 \"불러오지 못함\"만 쓴다.")

    L += p("### 4-4. 정리 (3·4번 키오스크 화면)", "",
           "| 쓴 것 | 어디에 | 왜 |", "|---|---|---|",
           "| JPanel 상속 (`MenuCard`) | 메뉴 카드 | 카드가 자기 메뉴를 기억 |",
           "| 줄마다 패널 + GridLayout(0, 1) | 장바구니 | 줄 안에 버튼 넣기 |",
           "| 같은 DAO 재사용 | 키오스크·POS 주문 | 같은 트랜잭션 규칙 |",
           "| JTabbedPane | 이용 현황 | 정보 두 묶음을 탭으로 |",
           "| GridBagLayout weightx 비율 | 가운데 70% | 양옆 여백 |",
           "| Thread + `interrupt()` | 30초 갱신 | 화면을 떠나면 멈추기 |",
           "| `KioskScreen` 구현 | `start()`·`stop()` | 열 때 준비, 닫을 때 정리 |")
    L += p("**스스로 확인:**", "",
           "1. `stop()`에서 `interrupt()`를 하지 않으면 화면을 나간 뒤 무슨 일이 생길까?",
           "2. 이용 현황의 \"예상 결제 금액\"과 ⑤ 이용 종료의 \"결제할 금액\"이 같은 값인 이유는?")

    # ------------------------------------------------------------ 5
    L += p("---", "", f"## {t5}", "",
           "| 내 코드 | 하는 일 | 쓰는 화면 |", "|---|---|---|",
           f"| {at(OD, r'public List<OrderDetailDTO> findDetailsByUsage')} `OrderDAO.findDetailsByUsage()` | 이용의 주문 상세 | {uses(r'findDetailsByUsage\(', (OD,))} |",
           f"| {at(OD, r'public int totalByUsage')} `OrderDAO.totalByUsage()` | 이용의 음식 금액 | {uses(r'totalByUsage\(', (OD, KST))} |",
           f"| {at(OD, r'public int countCooking')} `OrderDAO.countCooking()` | 조리중 주문 수 | {uses(r'\.countCooking\(', (OD,))} |",
           f"| {at(OD, r'public List<Object\[\]> findReady')} `OrderDAO.findReady()` | 조리완료 주문 (키오스크 알림) | {uses(r'findReady\(', (OD,))} |",
           f"| {at(ON, r'public static String of')} `OrderNo.of()` | A-001 / B-001 번호 | {uses(r'OrderNo\.of\(', (ON, OP))} |")
    return "\n".join(L)


# =============================================================== ② 송하안
PY, PAD, PH = "payment/PaymentDialog.java", "payment/PaymentDAO.java", "payment/PaymentHistoryPanel.java"
MBP, MBD = "member/MemberPanel.java", "member/MemberDAO.java"


def doc2():
    t1 = "1. 결제 화면 — PaymentDialog"
    t2 = "2. 회원 관리 — MemberPanel"
    t3 = "3. 결제 내역 — PaymentHistoryPanel"
    t4 = "4. 다른 사람 화면이 쓰는 내 코드"
    L = header("② 송하안", toc([(n, t[3:]) for n, t in enumerate([t1, t2, t3, t4], 1)]))

    # ------------------------------------------------------------ 1
    L += p("---", "", f"## {t1}")
    L += p(img("②송하안_2_결제화면"))
    L += p("**한 줄 요약:** 왼쪽에 받을 금액(이용료 + 음식)을, 오른쪽에 카드·포인트·현금 나누기와 키패드를 둔다.",
           "[결제하기] 한 번에 결제·결제 상세·회원 포인트·이용 상태·남은 게임 예약이 **한 트랜잭션**으로 바뀐다.")

    L += p("### 1-1. 결제 화면은 JPanel을 만들어 주는 클래스")
    L += code(PY, r"public static JPanel createPanel\(")
    L += code(PY, r"public static boolean open\(Component parent")
    L += p("- 이름은 Dialog지만 `JDialog`를 상속하지 않는다. 화면 패널(`root`)을 만들어 주기만 한다.",
           "- ⑤ 테이블 현황은 `createPanel()`로 패널을 받아 **CardLayout 카드로 덮어** 쓰고 (⑤ 문서 3-3), `open()`은 같은 패널을 팝업에 넣어 쓴다. 화면 하나를 두 가지로 쓴다.",
           "- 결제가 끝나거나 취소되면 `done.accept(true/false)`. `Consumer<Boolean>`은 \"값 하나를 받아서 무언가 하는\" 함수를 넘기는 자리다. 무엇을 할지는 부르는 쪽이 정한다.",
           "- 이미 결제된 이용이면 화면을 만들지 않고 `null`을 돌려준다 (두 직원이 동시에 결제하지 못하게).")

    L += p("### 1-2. 뼈대: 왼쪽·오른쪽 반반")
    L += code(PY, r'JLabel title = new JLabel\("결제"\)', r"root.add\(buttons, BorderLayout.SOUTH\)")
    L += p("생성자가 120줄이 넘어서 마지막 조립 부분만 잘라 왔다. 각 패널을 만드는 코드는 " + link(PY, find(PY, r"PaymentDialog\(int usageId, Consumer"), find(PY, r"recalc\(\);\s*$", find(PY, r"cancel.addActionListener"))) + "에 있다.", "",
           "| 패널 | Layout | 그림 번호 |", "|---|---|---|",
           "| `root` | BorderLayout: NORTH 제목, CENTER 본문, SOUTH 버튼 | — |",
           "| `body` | GridLayout(1, 2): 왼쪽 `left`, 오른쪽 `right` **반반** | — |",
           "| `left` → `info` | GridLayout(0, 1): 이용 시간·이용료·음식·회원 줄 | ① |",
           "| `left` → 항목 표 | JScrollPane(JTable) | ② |",
           "| `left` → `totalLabel` | 받을 금액 (30pt) | ③ |",
           "| `right` → `amounts` | GridLayout(0, 1): 카드·포인트·현금·적립 줄 | ④ |",
           "| `right` → `modes` | GridLayout(1, 4): 입력 칸 고르기·전액 버튼 | ⑤ |",
           "| `right` → `keypad` | GridLayout(4, 3): 숫자 키패드 | ⑥ |",
           "| `buttons` | FlowLayout(RIGHT): 경고 글, [취소], [결제하기] | ⑦ |")
    L += code(PY, r"JPanel amountRow\(JLabel t, JLabel v\)")
    L += p("- 한 줄 = GridLayout(1, 2)에 회색 제목 칸 + 흰 값 칸. 칸 사이 간격 1px에 바탕색이 비쳐서 선처럼 보인다 (⑥ 이용 현황과 같은 방법).")

    L += p("### 1-3. 결제 항목 만들기: 이용료 1줄 + 메뉴 줄")
    L += code(PY, r"void makeItems\(TableUsageDTO usage")
    L += p("- 첫 줄은 이용료: ⑤ `FeeCalculator.perPerson(분)` × 인원.",
           "- 메뉴는 ⑥ `OrderDAO.findDetailsByUsage()`로 받은 주문 상세를 **메뉴 번호 + 단가**가 같은 것끼리 합친다 (`LinkedHashMap` 키 `\"3/4500\"`). 여러 번 주문한 아메리카노가 영수증에 한 줄로 나온다.",
           "- 단가까지 키에 넣은 이유: 그사이 가격이 바뀌었으면 다른 줄로 남겨야 금액이 맞다.")

    L += p("### 1-4. 키패드로 카드·포인트 금액 넣기")
    L += code(PY, r"void press\(String key\)")
    L += p("- 지금 고른 칸(`editingCard`)에 숫자를 붙인다: `value * 10 + 숫자`. \"00\"은 `× 100`.",
           "- `freshInput`: 칸을 바꾸고 처음 누르는 숫자는 **새로 시작**한다 (원래 값 뒤에 붙지 않게).",
           "- 최대값을 넘으면 최대값으로 자른다: 카드는 받을 금액, 포인트는 `min(보유 포인트, 받을 금액)`.",
           "- [카드 금액 입력]·[포인트 입력]은 `JToggleButton` + `ButtonGroup`이라 하나만 눌린다. 비회원이면 [포인트 입력]이 꺼져 있다.")

    L += p("### 1-5. 현금은 자동, 넘치면 [결제하기]를 끈다")
    L += code(PY, r"int point\(\) \{", r"^\s+\}$")
    L += code(PY, r"void recalc\(\)")
    L += code(PAD, r"public static int earnRate\(")
    L += p("- **현금 = 받을 금액 − 포인트 − 카드.** 따로 입력하지 않는다.",
           "- 현금이 음수면(= 포인트 + 카드가 넘침) 빨간 경고를 쓰고 [결제하기]를 끈다 (② 시연 3단계).",
           "- 적립 포인트 = (카드 + 현금) × 등급 적립률. 포인트로 낸 금액에는 적립하지 않는다. 일반 1%, 실버 3%, 골드 5%.",
           "- 키패드·버튼이 무엇을 바꾸든 마지막에 `recalc()` 하나만 부르면 화면 전체가 맞춰진다.")

    L += p("### 1-6. [결제하기]: 트랜잭션 하나에 4개 테이블")
    L += code(PY, r"void pay\(\)")
    L += code(PAD, r"public int pay\(PaymentDTO p")
    L += p("| 순서 | 하는 일 | 테이블 | 누구 코드 |", "|---|---|---|---|",
           "| ① | 결제 1줄 INSERT, 새 결제 번호 받기 | `payment` | ② |",
           "| ② | 항목마다 INSERT | `payment_detail` | ② |",
           "| ③ | 포인트 = 전 − 사용 + 적립, 누적 결제로 등급 다시 계산 | `member` | ② `MemberDAO` |",
           "| ④ | '결제완료' + 끝난 시각 | `table_usage` | ⑤ `TableUsageDAO.finish(con, …)` |",
           "| ⑤ | 남은 게임 예약·호출 취소 | `game_rental` | ③ `GameDAO.cancelReservations(con, …)` |")
    L += p("- 다른 팀원 DAO에도 **같은 `con`을 넘긴다**. 그래서 ③·⑤의 변경까지 한 트랜잭션이고, 어디서든 실패하면 전부 rollback → \"아무것도 저장되지 않았습니다\".",
           "- 등급은 ①에서 결제를 넣은 **뒤** 누적 합계를 다시 센다. 같은 `con` 안이라 아직 commit 전인 이번 결제도 합계에 들어간다.")
    L += code(PAD, r"public static String gradeOf\(")
    L += p("- 누적 30만 원 이상 골드, 10만 원 이상 실버, 그 밖은 일반.")

    L += p("### 1-7. 정리", "",
           "| 쓴 것 | 어디에 | 왜 |", "|---|---|---|",
           "| 패널을 만들어 주는 클래스 | `createPanel()` / `open()` | 덮는 화면·팝업 둘 다 |",
           "| `Consumer<Boolean>` | 결제 끝 알림 | 끝난 뒤 할 일을 부르는 쪽이 정함 |",
           "| GridLayout(1, 2) / (4, 3) | 반반 / 키패드 | 같은 크기 칸 |",
           "| JToggleButton + ButtonGroup | 입력 칸 고르기 | 하나만 |",
           "| `LinkedHashMap` 합치기 | 결제 항목 | 같은 메뉴·단가는 한 줄 |",
           "| 계산 메서드 `cash()`·`earnPoint()` | 금액 | 값은 저장하지 않고 그때 계산 |",
           "| 트랜잭션 + `Connection` 넘기기 | 결제 | 4개 테이블을 한 덩어리로 |")
    L += p("**스스로 확인:**", "",
           "1. 받을 금액 35,500원, 포인트 1,000, 카드 20,000이면 현금과 (골드 회원) 적립 포인트는?",
           "2. 결제 트랜잭션 ④에서 이미 '결제완료'인 이용이라 실패하면, ①에서 넣은 결제 줄은 어떻게 될까?",
           "3. 결제 화면이 `JDialog`를 상속하지 않고 패널만 만드는 이유는?")

    # ------------------------------------------------------------ 2
    L += p("---", "", f"## {t2}")
    L += p(img("②송하안_1_회원관리"))
    L += p("**한 줄 요약:** 위 검색칸에 이름이나 전화번호 뒤 4자리를 칠 때마다 표가 걸러지고, 오른쪽 폼으로 등록·수정·삭제한다. 등급과 포인트는 결제가 바꾸므로 폼에서는 보기만 한다.")

    L += p("### 2-1. 뼈대")
    L += code(MBP, r"JPanel rightHolder = new JPanel", r"add\(rightHolder, BorderLayout.EAST\)")
    L += p("생성자가 길어서 마지막 조립 부분만 잘라 왔다. 각 패널을 만드는 코드는 " + link(MBP, find(MBP, r"public MemberPanel\(\)"), find(MBP, r"add\(rightHolder, BorderLayout.EAST\)")) + "에 있다.", "",
           "| 위치 | 패널 | Layout | 그림 번호 |", "|---|---|---|---|",
           "| NORTH | `top` 큰 검색칸 | FlowLayout(LEFT) | ① |",
           "| CENTER | `JScrollPane(table)` | — | ② |",
           "| EAST | `rightHolder` → NORTH `right` \"회원 정보\" | BorderLayout | ③ |",
           "| └ | `form` | GridBagLayout: 왼쪽 제목, 오른쪽 입력 | ④ |",
           "| └ | `buttons` | GridLayout(1, 3): [등록] [수정] [삭제] | ⑤ |")
    L += code(MBP, r'String\[\] titles = \{"이름 \*"', r"^\s+\}$")
    L += p("- 제목과 입력칸을 **배열 두 개**에 나란히 두고 `for`문으로 GridBagLayout에 붙인다. 줄이 늘어도 배열에 하나씩만 더하면 된다.",
           "- 전화번호는 칸 3개 + \"-\" 글자를 `phonePanel`(FlowLayout)로 묶어 한 칸에 넣었다. 성별은 `JRadioButton` 2개 + `ButtonGroup`.",
           "- `rightHolder`의 NORTH에 넣은 이유: 폼이 오른쪽 칸 높이만큼 늘어나지 않게 (④ 메뉴 관리의 `formHolder`와 같은 방법).")

    L += p("### 2-2. 칠 때마다 검색 + 누적 결제")
    L += code(MBP, r"public void refresh\(\)")
    L += code(MBD, r"public List<MemberDTO> search\(")
    L += p("- `name LIKE '%김%' OR phone3 = '5678'`: 한 칸으로 이름 일부와 전화번호 뒤 4자리를 같이 찾는다.",
           "- 검색칸 `KeyListener`의 `keyReleased`에서 `refresh()` (③ 게임 관리와 같은 방법).",
           f"- 누적 결제는 회원 테이블에 저장하지 않고 `payment`에서 `GROUP BY member_id`로 센다 ({at(MBD, r'public Map<Integer, Integer> totalPaidMap')}).")

    L += p("### 2-3. [등록]: 정규식 검사 → 중복 검사 → INSERT")
    L += code(MBP, r"boolean checkForm\(\)")
    L += code(MBP, r"void add\(\)")
    L += p("- `matches(\"[0-9]{4}\")`: **정규식**으로 \"숫자 정확히 4개\"인지 본다. `{2,3}`은 2~3개.",
           "- 같은 전화번호는 먼저 `isPhoneTaken()`으로 막는다. 그래도 동시에 두 명이 등록하면 DB의 `UNIQUE (phone1, phone2, phone3)`가 막고, 그때 오는 `SQLIntegrityConstraintViolationException`을 따로 `catch`해서 같은 안내를 띄운다.",
           "- 가입일은 `CURDATE()`, 등급·포인트는 DB 기본값(일반, 0).")

    L += p("### 2-4. [삭제]: 결제 기록은 비회원 결제로 남는다")
    L += code(MBP, r"void delete\(\)")
    L += p("- 메뉴·게임·룸은 기록이 있으면 못 지우게 했지만, 회원은 본인이 원하면 지운다 (1차 회의 결정).",
           "- 스키마에서 `payment.member_id`가 `FOREIGN KEY … ON DELETE SET NULL`이다. 회원을 지우면 DB가 그 회원의 결제를 자동으로 `member_id = NULL`(비회원)로 바꾼다. 결제 금액은 그대로라 매출에는 영향이 없다.")

    L += p("**스스로 확인:**", "",
           "1. 전화번호 뒤칸에 `12a4`를 넣으면 어느 줄에서 막힐까?",
           "2. `isPhoneTaken()`으로 이미 막는데 `SQLIntegrityConstraintViolationException`도 잡는 이유는?",
           "3. 회원을 지운 뒤 결제 내역 화면의 \"회원\" 칸에는 무엇이 보일까?")

    # ------------------------------------------------------------ 3
    L += p("---", "", f"## {t3}")
    L += p(img("②송하안_3_결제내역"))
    L += p("**한 줄 요약:** 기간과 결제 수단으로 결제를 찾고, 한 줄을 고르면 아래에 영수증을 글자로 그려 보여 준다.")

    L += p("### 3-1. 뼈대: JSplitPane")
    L += code(PH, r"public PaymentHistoryPanel\(\)")
    L += p("| 위치 | 패널 | Layout | 그림 번호 |", "|---|---|---|---|",
           "| NORTH | `top` 기간·결제 수단·[조회] | FlowLayout(LEFT) | ① |",
           "| CENTER | `split` 위 표, 아래 영수증 | **JSplitPane**(VERTICAL_SPLIT) | ② ③ |")
    L += p("- `JSplitPane`은 두 영역 사이에 **끌어서 크기를 바꾸는 막대**가 있다. `setResizeWeight(0.55)`: 창이 커질 때 위쪽이 55%를 가져간다.",
           "- 날짜 칸에는 처음부터 오늘 날짜(`LocalDate.now().toString()`)를 넣어 둔다.")

    L += p("### 3-2. 조회: 결제 수단에 따라 WHERE를 붙인다")
    L += code(PH, r"public void refresh\(\)")
    L += code(PAD, r"public List<Object\[\]> findList\(")
    L += p("- 날짜는 `UIUtil.toDate()`로 바꾸고, 잘못됐거나 시작이 끝보다 뒤면 막는다.",
           "- 결제 수단 \"카드\"면 `AND p.card_amount > 0`처럼 조건 **문자열을 골라 붙인다**. 사용자가 고른 값을 그대로 SQL에 넣지 않고, 정해진 4개 중 하나만 붙이므로 안전하다.",
           "- `LEFT JOIN member` + `COALESCE(m.name, '비회원')`: 회원이 없는(지워진) 결제도 빠지지 않고 \"비회원\"으로 나온다.")

    L += p("### 3-3. 영수증: String.format으로 줄 맞추기")
    L += code(PH, r"void showReceipt\(\)")
    L += p("- `StringBuilder`에 한 줄씩 붙여 `JTextArea`에 넣는다.",
           "- `%-12s` 왼쪽 정렬 12칸, `%3d` 오른쪽 정렬 3칸, `%,7d` 쉼표 넣고 7칸. 글꼴을 `MONOSPACED`(모든 글자 폭이 같음)로 해야 칸이 맞는다.",
           f"- 항목은 결제 상세를 메뉴와 JOIN 해서 읽는다 ({at(PAD, r'public List<Object\[\]> findDetails')}).")

    L += p("### 3-4. 정리 (2·3번)", "",
           "| 쓴 것 | 어디에 | 왜 |", "|---|---|---|",
           "| GridBagLayout + 배열 `for` | 회원 폼 | 제목·입력을 줄 맞춰 |",
           "| JRadioButton + ButtonGroup | 성별 | 둘 중 하나 |",
           "| KeyListener | 회원 검색 | 칠 때마다 조회 |",
           "| 정규식 `matches()` | 전화번호 | 숫자 개수 검사 |",
           "| UNIQUE + 예외 `catch` | 전화번호 중복 | DB에서도 한 번 더 |",
           "| `ON DELETE SET NULL` | 회원 삭제 | 결제는 비회원으로 남김 |",
           "| JSplitPane | 결제 내역 | 표와 영수증 크기 조절 |",
           "| `String.format` + MONOSPACED | 영수증 | 칸 맞추기 |")
    L += p("**스스로 확인:**", "",
           "1. 결제 수단을 \"포인트\"로 고르면 어떤 결제만 나올까?",
           "2. 영수증 글꼴을 보통 글꼴로 바꾸면 무엇이 달라질까?")

    # ------------------------------------------------------------ 4
    L += p("---", "", f"## {t4}", "",
           "| 내 코드 | 하는 일 | 쓰는 화면 |", "|---|---|---|",
           f"| {at(PY, r'public static JPanel createPanel')} `PaymentDialog.createPanel()` | 결제 화면 | {uses(r'PaymentDialog\.createPanel\(', (PY,))} |",
           f"| {at(PY, r'public static boolean open')} `PaymentDialog.open()` | 결제 팝업 | {uses(r'PaymentDialog\.open\(', (PY,))} |",
           f"| {at(MBD, r'public List<MemberDTO> search')} `MemberDAO.search()` | 회원 찾기 | {uses(r'memberDAO\.search\(|MemberDAO\(\)\.search\(', (MBD, MBP))} |",
           f"| {at(MBD, r'public MemberDTO findById')} `MemberDAO.findById()` | 회원 한 명 | {uses(r'(memberDAO|MemberDAO\(\))\.findById\(', (MBD, PY))} |")
    return "\n".join(L)


# =============================================================== ① 김재민
SP, SDL, SD = "staff/StaffPanel.java", "staff/StaffDialog.java", "staff/StaffDAO.java"
PWU, WS, WL, SLD = "staff/PasswordUtil.java", "staff/WorkSalaryPanel.java", "staff/WorkLogDAO.java", "staff/SalaryDAO.java"
SLP, SLDAO, BC = "staff/SalesPanel.java", "staff/SalesDAO.java", "staff/BarChart.java"
CK, AU = "staff/CheckDialog.java", "common/AuthDialog.java"


def doc1():
    t1 = "1. 직원 관리 — StaffPanel"
    t2 = "2. 직원 정보 팝업 — StaffDialog"
    t3 = "3. 근무·급여 관리 — WorkSalaryPanel"
    t4 = "4. 매출 관리 — SalesPanel"
    t5 = "5. 출근·퇴근·관리자 확인 창 — CheckDialog"
    t6 = "6. 다른 사람 화면이 쓰는 내 코드"
    L = header("① 김재민", toc([(n, t[3:]) for n, t in enumerate([t1, t2, t3, t4, t5, t6], 1)]))

    # ------------------------------------------------------------ 1
    L += p("---", "", f"## {t1}")
    L += p(img("①김재민_1_직원관리"))
    L += p("**한 줄 요약:** 위 토글 버튼(전체/정규직/시간제)과 검색칸으로 직원을 걸러 표에 보여 주고, 아래 버튼으로 추가·변경·퇴사 처리·메모를 한다. 직원은 지우지 않고 '퇴사'로만 바꾼다.")

    L += p("### 1-1. 뼈대")
    L += code(SP, r"JPanel top = new JPanel\(new FlowLayout", r"add\(bottom, BorderLayout.SOUTH\)")
    L += p("| 위치 | 패널 | Layout | 그림 번호 |", "|---|---|---|---|",
           "| (전체) | `StaffPanel` | BorderLayout(0, 8) | — |",
           "| NORTH | `top` 토글 3개 + 검색칸 | FlowLayout(LEFT) | ① |",
           "| CENTER | `JScrollPane(table)` | — | ② |",
           "| SOUTH | `bottom` [추가] [변경] [퇴사 처리] [메모 보기] | FlowLayout(LEFT) | ③ |")
    L += p("- 토글 버튼 3개는 `for`문으로 만든다. `JToggleButton` + `ButtonGroup`이라 하나만 눌리고, 누르면 `typeFilter`를 바꾸고 `refresh()`.",
           "- 람다 안에서 `type`을 쓸 수 있는 것은 `for (String type : …)`의 `type`이 반복마다 새 변수이기 때문이다.",
           "- 상태 칸(10번 열)에는 **셀 렌더러**를 붙였다. 표가 칸을 그릴 때마다 `getTableCellRendererComponent()`를 부르는데, 값이 \"퇴사\"면 빨간 굵은 글씨로 바꿔 돌려준다.")

    L += p("### 1-2. 조회: '전체'면 조건을 끄는 SQL")
    L += code(SP, r"public void refresh\(\)")
    L += code(SD, r"public List<StaffDTO> find\(")
    L += p("- `(? = '전체' OR emp_type = ?)`: 첫 물음표에 \"전체\"가 들어가면 앞이 참이라 고용 형태를 보지 않는다. SQL을 두 개 만들지 않고 하나로 쓴다.",
           "- `ORDER BY (status = '퇴사')`: 퇴사면 1, 아니면 0이라 **재직자가 먼저** 나온다.")

    L += p("### 1-3. [퇴사 처리]: DELETE 대신 UPDATE")
    L += code(SP, r"void retire\(\)")
    L += p(f"- 직원은 근무 기록·급여·결제와 연결돼 있어서 지우지 않는다. `status = '퇴사'`로만 바꾼다 ({at(SD, r'public void retire')}).",
           "- 퇴사자는 표에 남지만 로그인·출근이 막힌다 (5-3).",
           f"- [메모 보기]는 `MemoDialog`: 500자까지 쓰고 `updateMemo()`로 저장 ({at('staff/MemoDialog.java', r'memo.length\(\) > 500')}).")

    L += p("**스스로 확인:**", "",
           "1. \"정규직\" 토글을 누르고 검색칸에 `kim`을 치면 SQL의 물음표 4개에는 각각 무엇이 들어갈까?",
           "2. 퇴사 처리를 DELETE로 했다면 어떤 화면에서 문제가 생길까?")

    # ------------------------------------------------------------ 2
    L += p("---", "", f"## {t2}")
    L += p(img("①김재민_2_직원정보팝업"))
    L += p("**한 줄 요약:** [추가]·[변경]이 같은 팝업을 쓴다. 입력을 차례로 검사하고, 비밀번호는 솔트를 붙여 SHA-256으로 바꿔서 저장한다.")

    L += p("### 2-1. 하나의 팝업으로 추가·변경")
    L += code(SDL, r"public static boolean open\(Component parent")
    L += p("- `old == null`이면 추가, 아니면 변경. 제목·비밀번호 칸 이름·재직 상태 줄이 `old`에 따라 달라진다.",
           "- `APPLICATION_MODAL`이라 `setVisible(true)`에서 창이 닫힐 때까지 멈춘다. 닫힌 뒤 `saved`를 돌려주면, 부른 쪽(`StaffPanel`)은 `true`일 때만 표를 새로 읽는다.")

    L += p("### 2-2. 뼈대: GridLayout(0, 2) + addRow")
    L += code(SDL, r"JPanel form = new JPanel\(new GridLayout\(0, 2", r'addRow\(form, "주소", addressField\)')
    L += code(SDL, r"void addRow\(JPanel form")
    L += p("| 패널 | Layout | 그림 번호 |", "|---|---|---|",
           "| `form` | GridLayout(0, 2): 왼쪽 제목, 오른쪽 입력. 행 수 0 = 넣는 만큼 | ① |",
           "| `phonePanel` | FlowLayout: 칸 3개 + \" - \" | ② |",
           "| `rolePanel` | JRadioButton 2개 + ButtonGroup | ③ |",
           "| `typeCombo` | JComboBox 정규직/시간제 | ④ |",
           "| `wageField` / `monthlyField` | 시급 / 월 기본급 | ⑤ |",
           "| `dayPanel` | FlowLayout: 요일 JCheckBox 7개 | ⑥ |",
           "| `buttons` | FlowLayout(RIGHT): [저장] [취소] | ⑦ |")
    L += p("- `addRow()`는 제목 `JLabel`과 입력 칸을 한 번에 넣는다. GridLayout은 넣는 순서대로 왼→오른쪽, 위→아래로 채우므로 두 개씩 넣으면 한 줄이 된다.")

    L += p("### 2-3. 고용 형태에 따라 칸 켜고 끄기")
    L += code(SDL, r"void updateTypeFields\(\)")
    L += p("- `typeCombo`의 `ItemListener`에서 `SELECTED`일 때만 부른다 (바뀔 때 해제·선택 두 번 오기 때문).",
           "- 시간제면 시급만, 정규직이면 월 기본급만 쓸 수 있다. 못 쓰는 칸은 `setEnabled(false)`로 회색.")

    L += p("### 2-4. [저장]: 검사 순서")
    L += code(SDL, r"boolean isDigits\(String text")
    L += code(SDL, r"void save\(\)")
    L += p("| 순서 | 검사 | 막히면 |", "|---|---|---|",
           "| 1 | 이름·아이디가 비었나 | 입력하세요 |",
           "| 2 | 전화번호가 숫자 2~3 / 3~4 / 4자리인가 (`isDigits`, 정규식) | 숫자만 |",
           "| 3 | 추가인데 비밀번호가 비었나 | 입력하세요 |",
           "| 4 | 비밀번호 = 확인 | 다릅니다 |",
           "| 5 | 4자 이상 | 짧습니다 |",
           f"| 6 | 시급 ≥ 최저시급 `MIN_WAGE` ({at(SDL, r'public static final int MIN_WAGE')}) | 최저시급 이상 |",
           "| 7 | 입사일이 날짜인가 | 형식 |",
           "| 8 | 아이디 중복 (`isLoginIdTaken(아이디, 내 번호)`) | 이미 쓰는 아이디 |")
    L += p("- 근무 요일은 체크된 것만 `\"월,수,금\"`처럼 쉼표로 이어 한 칸에 저장한다.",
           "- 중복 검사에 **내 번호**를 넘기는 이유: 변경할 때 아이디를 그대로 두면 나 자신과 겹치므로, 나는 빼고 센다.")

    L += p("### 2-5. 비밀번호는 솔트 + SHA-256")
    L += code(PWU, r"public static String newSalt\(\)")
    L += code(PWU, r"public static String hash\(String password")
    L += code(SD, r"public void update\(StaffDTO s\)")
    L += p("- 비밀번호 그대로가 아니라 `SHA-256(솔트 + 비밀번호)` 64자리를 저장한다. 해시는 되돌릴 수 없어서 DB가 새어도 비밀번호를 바로 알 수 없다.",
           "- **솔트**: 직원마다 다른 무작위 16자리. 같은 비밀번호 `1234`라도 직원마다 해시가 달라진다.",
           "- 변경 때 새 비밀번호 칸을 비우면 `update()`가 `password = ?, salt = ?`를 SQL에 **붙이지 않는다**. 그래서 원래 비밀번호가 그대로 남는다.",
           "- 로그인 때는 저장된 솔트로 다시 해시해서 비교한다 (5-2).")

    L += p("**스스로 확인:**", "",
           "1. 두 직원이 비밀번호를 똑같이 `1234`로 정하면 DB의 `password` 칸은 같을까?",
           "2. 시간제를 고르고 시급에 9,000을 넣으면 몇 번째 검사에서 막힐까?",
           "3. 변경 팝업에서 아이디를 그대로 두고 저장해도 \"이미 쓰는 아이디\"가 뜨지 않는 이유는?")

    # ------------------------------------------------------------ 3
    L += p("---", "", f"## {t3}")
    L += p(img("①김재민_3_근무급여관리"))
    L += p("**한 줄 요약:** 직원과 월을 고르면 왼쪽에 그달 출퇴근 기록, 오른쪽에 급여 계산이 나온다. 급여를 확정하면 그달 기록은 더 고칠 수 없다.")

    L += p("### 3-1. 뼈대: JSplitPane 좌우")
    L += code(WS, r"JPanel logButtons = new JPanel", r"add\(split, BorderLayout.CENTER\)")
    L += p("생성자 앞부분(위 조회 줄)과 버튼 연결은 " + link(WS, find(WS, r"public WorkSalaryPanel\(\)"), block_end(WS, find(WS, r"public WorkSalaryPanel\(\)"))) + "에 있다.", "",
           "| 위치 | 패널 | Layout | 그림 번호 |", "|---|---|---|---|",
           "| NORTH | `top` 직원 콤보 + 월 + [조회] | FlowLayout(LEFT) | ① |",
           "| CENTER | `split` | **JSplitPane**(HORIZONTAL_SPLIT), 왼쪽 60% | ② |",
           "| └ 왼쪽 | `left` \"근무 기록 (work_log)\" 표 | BorderLayout + TitledBorder | ③ |",
           "| └ 왼쪽 아래 | `logButtons` [시간 수정] [기록 삭제] | FlowLayout | ④ |",
           "| └ 오른쪽 | `right` \"급여 계산\" → `form` + `warnLabel` | GridLayout(0, 2) | ⑤ |",
           "| └ 오른쪽 아래 | `salaryButtons` [급여 확정] [지급 완료 처리] | FlowLayout | ⑥ |")
    L += p("- `setResizeWeight(0.6)`: 창이 커질 때 늘어난 폭의 60%를 왼쪽 표가 가져간다.",
           "- 추가 수당은 `JSpinner`. `ChangeListener`로 값이 바뀔 때마다 `showTotal()`이 지급액을 다시 쓴다.")

    L += p("### 3-2. 실근무 시간: 휴게 시간 빼기")
    L += code(WL, r"public static int workMinutes\(")
    L += p("- 근로기준법대로 8시간 이상이면 1시간, 4시간 이상이면 30분을 뺀다.",
           f"- 퇴근을 찍을 때 계산해서 `work_minutes` 칸에 저장한다 ({at(WL, r'public int clockOut\(')}).")

    L += p("### 3-3. 그달 기록 읽고 급여 계산")
    L += code(WS, r"void load\(\)")
    L += p("- 퇴근을 안 찍은 날은 `missing`으로 세고 합계에서 뺀다. 빨간 `warnLabel`로 알려 준다.",
           "- **이미 확정된 달**이면 `salary` 테이블에 저장된 값을 그대로 보여 준다 (나중에 시급이 바뀌어도 그달 급여는 그대로).",
           "- 확정 전이면 그때 계산: 시간제는 `분 × 시급 / 60`, 정규직은 월 기본급.")
    L += code(WS, r"void setButtons\(\)")
    L += p("- 확정된 달이면 시간 수정·삭제·추가 수당·확정이 모두 꺼진다. [지급 완료 처리]는 확정됐고 '미지급'일 때만 켜진다.",
           "- 버튼을 켜고 끄는 규칙을 **한 메서드**에 모아서, 무엇을 하든 마지막에 `setButtons()`만 부른다.")

    L += p("### 3-4. [시간 수정]: 팝업 안에 패널 넣기")
    L += code(WS, r"void editTime\(\)")
    L += p("- `JOptionPane.showConfirmDialog()`의 메시지 자리에 문자열 대신 **패널**(GridLayout)을 넣으면 입력 칸 여러 개짜리 팝업이 된다.",
           "- `LocalDateTime.parse()`가 실패하면 형식 오류. 퇴근이 출근보다 앞이거나 사유가 비었으면 막는다.",
           "- 사유는 `note` 칸에 남는다. 누가 왜 고쳤는지 기록하기 위해서다.")

    L += p("### 3-5. [급여 확정]: UNIQUE로 두 번 확정 막기")
    L += code(WS, r"void confirmSalary\(\)")
    L += p("- 달이 끝나기 전에는 확정할 수 없다.",
           "- `salary` 테이블은 `UNIQUE (staff_id, pay_month)`. 같은 달을 또 넣으면 DB가 `SQLIntegrityConstraintViolationException`을 던지고, 그것을 잡아 \"이미 확정된 달입니다.\"를 띄운다.",
           f"- 지급 완료는 `status = '지급완료', pay_date = CURDATE()` ({at(SLD, r'public void markPaid')}).")

    L += p("**스스로 확인:**", "",
           "1. 09:00 출근 18:00 퇴근이면 `work_minutes`는?",
           "2. 시급 11,000원 시간제 직원이 한 달 6,000분 일했으면 기본 급여는?",
           "3. 급여를 확정한 뒤 직원 시급을 올리면 그달 급여 화면은 바뀔까?")

    # ------------------------------------------------------------ 4
    L += p("---", "", f"## {t4}")
    L += p(img("①김재민_4_매출관리"))
    L += p("**한 줄 요약:** 기간을 정하면 위 숫자 카드 4개, 가운데 기간별 표와 막대그래프, 아래 메뉴 판매 순위가 한 번에 바뀐다. 그래프는 라이브러리 없이 직접 그린다.")

    L += p("### 4-1. 뼈대")
    L += code(SLP, r"JPanel cards = new JPanel\(new GridLayout\(1, 4", r"add\(rankBox, BorderLayout.SOUTH\)")
    L += code(SLP, r"JPanel card\(String title, JLabel value\)")
    L += p("| 위치 | 패널 | Layout | 그림 번호 |", "|---|---|---|---|",
           "| NORTH → NORTH | `condition` 일별/월별 + 기간 + [조회] | FlowLayout(LEFT) | ① |",
           "| NORTH → CENTER | `cards` 숫자 카드 4개 | GridLayout(1, 4) | ② |",
           "| CENTER 왼쪽 | `periodBox` 기간별 매출 표 | GridLayout(1, 2) | ③ |",
           "| CENTER 오른쪽 | `chartBox` → `BarChart` | 〃 | ④ |",
           "| SOUTH | `rankBox` 비율 글 + 순위 표 | BorderLayout | ⑤ |")
    L += p("- 카드는 `card(제목, 값 글자)` 하나로 4개를 만든다. 테두리 제목은 `TitledBorder`.",
           "- 일별/월별 라디오는 `ItemListener`에서 `SELECTED`일 때 바로 `refresh()`.")

    L += p("### 4-2. 조회: 쿼리 3개")
    L += code(SLP, r"public void refresh\(\)")
    L += code(SLDAO, r"public List<Object\[\]> byPeriod\(")
    L += p("- `DATE_FORMAT(pay_time, '%Y-%m-%d')`로 날짜만 남기고 `GROUP BY period` → 하루에 한 줄. 월별이면 `'%Y-%m'` → 한 달에 한 줄.",
           "- 포맷 문자열은 `monthly`에 따라 **정해진 두 개 중 하나**만 SQL에 붙이므로 안전하다. 날짜 값은 `?`로 넣는다.",
           f"- 이용료/메뉴 비율은 `byItemType()` ({at(SLDAO, r'public List<Object\[\]> byItemType')}), 순위는 `menuRanking()` ({at(SLDAO, r'public List<Object\[\]> menuRanking')}).")
    L += code(SLP, r"void showPeriod\(List<Object\[\]> rows\)")
    L += p("- 표에 한 줄씩 넣으면서 합계를 더해 위 카드를 채우고, 마지막에 `chart.setData(날짜들, 금액들)`.")

    L += p("### 4-3. 막대그래프: paintComponent 직접 그리기")
    L += code(BC, r"public void setData\(")
    L += code(BC, r"public void paintComponent\(Graphics g\)")
    L += p("- `JPanel`을 상속하고 `paintComponent()`를 덮어쓴다. Swing이 화면을 그릴 때 이 메서드를 부르고, `setData()`의 `repaint()`가 \"다시 그려 줘\"를 요청한다.",
           "- 좌표는 **왼쪽 위가 (0, 0)**, 아래로 갈수록 y가 크다. 그래서 막대 위쪽 y = `bottom − 막대 높이`.",
           f"- 눈금 간격은 `niceStep()`이 1·2·5 × 10ⁿ 중 하나로 맞춘다 ({at(BC, r'static int niceStep')}). 그래서 축이 25,000·50,000처럼 깔끔하다.",
           "- 막대가 많아 칸이 좁으면 `every`개마다 한 번만 날짜를 쓴다. 칸이 60px보다 넓을 때만 막대 위에 금액을 쓴다.",
           "- `(long) v * 높이 / axisMax`: 금액 × 픽셀이 int 범위를 넘지 않게 long으로 계산한다.")

    L += p("### 4-4. 정리 (3·4번)", "",
           "| 쓴 것 | 어디에 | 왜 |", "|---|---|---|",
           "| JSplitPane | 근무·급여 | 표와 계산 크기 조절 |",
           "| JSpinner + ChangeListener | 추가 수당 | 바꿀 때마다 지급액 |",
           "| 버튼 상태 메서드 하나 | `setButtons()` | 확정 후 잠그기 |",
           "| JOptionPane + 패널 | 시간 수정 | 칸 여러 개짜리 팝업 |",
           "| UNIQUE + 예외 `catch` | 급여 확정 | 두 번 확정 막기 |",
           "| `DATE_FORMAT` + `GROUP BY` | 매출 | 일별·월별 합계 |",
           "| `paintComponent` | 막대그래프 | 직접 그리기 |")
    L += p("**스스로 확인:**", "",
           "1. 월별로 바꾸면 `byPeriod()`의 SQL에서 무엇이 달라질까?",
           "2. `setData()`에서 `repaint()`를 빼면 어떻게 될까?")

    # ------------------------------------------------------------ 5
    L += p("---", "", f"## {t5}")
    L += p(img("①김재민_5_출근확인창"))
    L += p("**한 줄 요약:** 출근·퇴근·화면 잠금 해제·관리자 확인이 모두 이 창 하나를 쓴다. 아이디·비밀번호를 확인한 뒤 `mode`에 따라 하는 일만 다르고, 3번 틀리면 30초 잠긴다.")

    L += p("### 5-1. 뼈대와 모드")
    L += code(CK, r"public static StaffDTO show\(Component parent")
    L += code(CK, r"JLabel guide = new JLabel", r"getRootPane\(\).setDefaultButton\(okButton\)")
    L += p("| 위치 | 패널 | Layout | 그림 번호 |", "|---|---|---|---|",
           "| NORTH | `guide` 안내 글 | — | ① |",
           "| CENTER → CENTER | `form` 아이디·비밀번호 | GridLayout(2, 2) | ② |",
           "| CENTER → SOUTH | `message` 빨간 글 | — | ③ |",
           "| SOUTH | `buttons` [확인] [취소] | FlowLayout(RIGHT) | ④ |")
    L += p(f"- 모드는 상수 4개: `CLOCK_IN`, `CLOCK_OUT`, `UNLOCK`, `ADMIN` ({at(CK, r'CLOCK_IN = 1')}). 제목·안내 글도 모드로 고른다.",
           "- 아이디 칸에서 Enter → 비밀번호 칸으로, 비밀번호 칸에서 Enter → 확인. `setDefaultButton(okButton)`이라 어디서 Enter를 쳐도 [확인]이다.",
           "- `show()`는 맞으면 그 직원(`StaffDTO`)을, 취소하면 `null`을 돌려준다.")

    L += p("### 5-2. [확인]: 같은 솔트로 다시 해시해서 비교")
    L += code(CK, r"void check\(\)")
    L += p("- 아이디로 직원을 찾고, 입력한 비밀번호를 **저장된 솔트**로 해시해서 저장된 해시와 같은지 본다 (2-5).",
           "- 아이디가 없을 때와 비밀번호가 틀릴 때 같은 안내를 띄운다. 어느 쪽이 틀렸는지 알려 주지 않기 위해서다.",
           "- 퇴사자는 비밀번호가 맞아도 막는다.")

    L += p("### 5-3. 비밀번호가 맞은 뒤: mode별 switch")
    L += code(CK, r"boolean afterPasswordOk\(StaffDTO staff\)")
    L += p("| 모드 | 하는 일 |", "|---|---|",
           "| `CLOCK_IN` | 이미 출근 중이면 안내만 하고, 아니면 `work_log` INSERT |",
           "| `CLOCK_OUT` | 퇴근 안 한 기록(`findOpen`)이 없으면 막고, 있으면 퇴근 시각·실근무 분 UPDATE |",
           "| `UNLOCK` | 지금 출근 중인 직원만 화면 잠금을 풀 수 있다 |",
           "| `ADMIN` | 권한이 '관리자'여야 한다 |")

    L += p("### 5-4. 3번 틀리면 30초 잠금: static + Timer")
    L += code(CK, r"void fail\(\)")
    L += code(CK, r"void showLockState\(\)")
    L += p("- `failCount`, `lockedUntil`이 `static`이다. 창을 닫고 다시 열어도 (새 객체여도) 잠금이 이어진다.",
           "- `lockedUntil` = 지금 시각(ms) + 30,000. 잠겼는지는 `System.currentTimeMillis() < lockedUntil`로 본다.",
           "- `javax.swing.Timer(1000, …)`가 1초마다 `showLockState()`를 불러 남은 초를 보여 주고, 풀리면 [확인]을 다시 켠다.",
           f"- 창을 닫을 때 `dispose()`를 덮어써서 타이머를 멈춘다 ({at(CK, r'public void dispose\(\)')}).")

    L += p("### 5-5. 관리자 확인은 다른 화면에서도")
    L += code(AU, r"public static boolean confirmAdmin\(")
    L += p("- 관리자 확인이 맞으면 `Session.unlockAdmin()`으로 \"지금 관리자 모드\"를 기록한다.",
           "- 키오스크 시작·끄기·룸 바꾸기(③)는 `AuthDialog.confirmAdmin()`을, POS 메인 화면의 관리자 모드 전환은 `CheckDialog.show(…, ADMIN)`을 바로 부른다 (6번 표).",
           "- `false`를 돌려주는 경우(출근 기록 없음, 권한 없음)는 창을 닫지 않고 빨간 글로 이유만 보여 준다. `true`면 `result`에 직원을 넣고 닫는다.")

    L += p("### 5-6. 정리 (1·2·5번)", "",
           "| 쓴 것 | 어디에 | 왜 |", "|---|---|---|",
           "| JToggleButton + ButtonGroup | 직원 고용 형태 | 하나만 눌림 |",
           "| 셀 렌더러 | 퇴사자 빨간 글씨 | 칸마다 모양 다르게 |",
           "| `(? = '전체' OR …)` | 직원 조회 | SQL 하나로 |",
           "| GridLayout(0, 2) + `addRow()` | 직원 팝업 | 제목·입력 줄 맞추기 |",
           "| 솔트 + SHA-256 | 비밀번호 | 원래 값을 저장하지 않음 |",
           "| 모드 상수 + switch | 확인 창 | 창 하나로 4가지 |",
           "| static 필드 + Timer | 잠금 | 창을 다시 열어도 30초 |")
    L += p("**스스로 확인:**", "",
           "1. 비밀번호를 3번 틀리고 창을 닫았다가 바로 다시 열면 어떻게 될까? 왜?",
           "2. 출근하지 않은 직원이 [퇴근]을 누르고 맞는 비밀번호를 넣으면 어느 `case`에서 막힐까?",
           "3. 아이디가 없을 때와 비밀번호가 틀릴 때 안내를 같게 한 이유는?")

    # ------------------------------------------------------------ 6
    L += p("---", "", f"## {t6}", "",
           "| 내 코드 | 하는 일 | 쓰는 화면 |", "|---|---|---|",
           f"| {at(CK, r'public static StaffDTO show')} `CheckDialog.show()` | 출근·퇴근·관리자 확인 | {uses(r'CheckDialog\.show\(', (CK,))} |",
           f"| {at(AU, r'public static boolean confirmAdmin')} `AuthDialog.confirmAdmin()` | 관리자 확인 후 관리자 모드 | {uses(r'AuthDialog\.confirmAdmin\(', (AU,))} |",
           f"| {at(WL, r'public List<Object\[\]> findOnDuty')} `WorkLogDAO.findOnDuty()` | 지금 근무 중인 직원 | {uses(r'\.findOnDuty\(', (WL,))} |")
    return "\n".join(L)


DOCS = [("①김재민.md", doc1), ("④박준영.md", doc4), ("⑤서윤채.md", doc5), ("③김은별.md", doc3), ("⑥김하진.md", doc6), ("②송하안.md", doc2)]

if __name__ == "__main__":
    texts = [(name, build()) for name, build in DOCS]
    if missing:
        print("소스에서 찾지 못한 코드가 있어 문서를 만들지 않았습니다:")
        for m in missing:
            print("  -", m)
        sys.exit(1)
    for name, text in texts:
        with open(os.path.join(OUT_DIR, name), "w", encoding="utf-8") as f:
            f.write(text)
        print(name, "를 만들었습니다.")
