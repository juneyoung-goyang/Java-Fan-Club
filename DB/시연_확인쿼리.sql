-- =====================================================================
-- 시연할 때 MySQL Workbench에서 "DB가 바뀐 것"을 보여 주는 조회문
-- 사용법: 이 파일을 Workbench에서 열고, 화면에서 버튼을 누른 뒤
--         그 차례의 SELECT 한 줄에 커서를 두고 Ctrl+Enter (그 줄만 실행)
-- 모두 SELECT라서 데이터를 바꾸지 않는다. 최근 것이 맨 위에 오도록 정렬했다.
-- =====================================================================
USE dicepos;

-- ---------------------------------------------------------------------
-- 1. ④ 박준영 — 출근, 메뉴 관리, 발주·입고
-- ---------------------------------------------------------------------
-- [출근] 후: 퇴근 시각이 비어 있는 줄이 근무 중
SELECT w.log_id, s.name, w.clock_in, w.clock_out FROM work_log w JOIN staff s ON s.staff_id = w.staff_id WHERE w.work_date = CURDATE() ORDER BY w.log_id DESC;
-- 메뉴 등록·수정·품절 후: 새 메뉴가 맨 위, 품절이면 sold_out = 1
SELECT menu_id, name, category, price, stock, sold_out FROM menu ORDER BY menu_id DESC LIMIT 10;
-- [발주 요청] 후: 상태 '요청' / [입고 처리] 후: '입고'와 입고 시각
SELECT po_id, supplier, order_date, total_amount, status, receive_date FROM purchase_order ORDER BY po_id DESC LIMIT 5;
-- 발주 상세 (어떤 품목을 몇 개)
SELECT d.po_id, d.item_type, COALESCE(m.name, g.name) AS 품목, d.qty, d.unit_cost, d.amount FROM purchase_order_detail d LEFT JOIN menu m ON m.menu_id = d.menu_id LEFT JOIN game g ON g.game_id = d.game_id ORDER BY d.po_detail_id DESC LIMIT 5;

-- ---------------------------------------------------------------------
-- 2. ⑤ 서윤채 — 테이블 설정, 요금 설정, 이용 시작
-- ---------------------------------------------------------------------
SELECT table_no, table_name, capacity, is_active FROM cafe_table ORDER BY table_no;
SELECT fee_id, base_minutes, base_price, extra_unit, extra_price, apply_date FROM fee_setting ORDER BY apply_date DESC;
-- [이용 시작] 후: 상태 '이용중', 퇴장 시각 비어 있음
SELECT u.usage_id, t.table_name, m.name AS 회원, u.people, u.start_time, u.end_time, u.status FROM table_usage u JOIN cafe_table t ON t.table_no = u.table_no LEFT JOIN member m ON m.member_id = u.member_id ORDER BY u.usage_id DESC LIMIT 5;

-- ---------------------------------------------------------------------
-- 3. ③ 김은별 — 게임 관리, 추천, 대여·예약·반납
-- ---------------------------------------------------------------------
-- 게임 등록·폐기 후: 보유 수량(stock)
SELECT game_id, name, genre, stock, location FROM game ORDER BY game_id DESC LIMIT 5;
-- 키오스크 추천 후: 추천 기록, 고른 게임은 chosen = 1
SELECT r.rec_id, t.table_name, g.name, r.rec_time, r.chosen FROM recommend r JOIN table_usage u ON u.usage_id = r.usage_id JOIN cafe_table t ON t.table_no = u.table_no JOIN game g ON g.game_id = r.game_id ORDER BY r.rec_id DESC LIMIT 6;
-- 대여·예약·반납·호출: 상태가 대여중 → 반납, 다음 예약이 예약 → 호출 → 대여중
SELECT gr.rental_id, g.name, t.table_name, gr.status, gr.request_time, gr.start_time, gr.return_time FROM game_rental gr JOIN game g ON g.game_id = gr.game_id JOIN table_usage u ON u.usage_id = gr.usage_id JOIN cafe_table t ON t.table_no = u.table_no ORDER BY gr.rental_id DESC LIMIT 5;

-- ---------------------------------------------------------------------
-- 4. ⑥ 김하진 — 주문 (키오스크 / POS), 호출
-- ---------------------------------------------------------------------
-- [주문하기] 후: 경로(POS / 키오스크), 상태 '조리중' / [호출] 후: '조리완료'
SELECT o.order_id, t.table_name, o.channel, o.order_time, o.total_amount, o.status FROM orders o JOIN table_usage u ON u.usage_id = o.usage_id JOIN cafe_table t ON t.table_no = u.table_no ORDER BY o.order_id DESC LIMIT 5;
-- 주문 상세
SELECT d.order_id, m.name, d.qty, d.unit_price, d.subtotal FROM order_detail d JOIN menu m ON m.menu_id = d.menu_id ORDER BY d.order_detail_id DESC LIMIT 8;
-- 주문하면 재고가 줄어든 것 (주문한 메뉴 이름으로 바꿔서 실행)
SELECT menu_id, name, stock, sold_out FROM menu WHERE name IN ('콜라', '라면');

-- ---------------------------------------------------------------------
-- 5. ② 송하안 — 결제, 회원
-- ---------------------------------------------------------------------
-- [결제하기] 후: 결제 한 줄 (카드·현금·포인트 나눔, 적립 포인트)
SELECT p.pay_id, t.table_name, m.name AS 회원, p.pay_time, p.total_amount, p.card_amount, p.cash_amount, p.point_amount, p.earn_point FROM payment p JOIN table_usage u ON u.usage_id = p.usage_id JOIN cafe_table t ON t.table_no = u.table_no LEFT JOIN member m ON m.member_id = p.member_id ORDER BY p.pay_id DESC LIMIT 3;
-- 결제 상세 (이용료 + 음식)
SELECT d.pay_id, d.item_type, m.name, d.qty, d.unit_price, d.subtotal FROM payment_detail d LEFT JOIN menu m ON m.menu_id = d.menu_id ORDER BY d.pay_detail_id DESC LIMIT 8;
-- 결제하면 이용이 '결제완료'로 바뀐 것 (트랜잭션으로 같이 바뀜)
SELECT usage_id, table_no, start_time, end_time, status FROM table_usage ORDER BY usage_id DESC LIMIT 3;
-- 회원 포인트·등급 (김민수 = 전화 뒤 5678)
SELECT member_id, name, phone3, grade, point FROM member WHERE phone3 = '5678';
-- 회원 등록·수정·삭제 후: 최근 회원
SELECT member_id, name, CONCAT(phone1, '-', phone2, '-', phone3) AS 전화, gender, grade, point, join_date FROM member ORDER BY member_id DESC LIMIT 5;

-- ---------------------------------------------------------------------
-- 6. ① 김재민 — 직원, 근무·급여, 매출, 퇴근
-- ---------------------------------------------------------------------
-- 직원 추가·수정 후 (비밀번호는 해시로 저장된 것도 보여 주기)
SELECT staff_id, name, login_id, LEFT(password, 16) AS 비밀번호_해시_앞부분, role, emp_type, work_days, status FROM staff ORDER BY staff_id DESC LIMIT 5;
-- 급여 확정·지급 후
SELECT s.name, sa.pay_month, sa.work_minutes, sa.base_amount, sa.extra_amount, sa.total_pay, sa.status, sa.pay_date FROM salary sa JOIN staff s ON s.staff_id = sa.staff_id ORDER BY sa.salary_id DESC LIMIT 5;
-- 매출 화면과 같은 숫자 (월별 합계, GROUP BY)
SELECT DATE_FORMAT(pay_time, '%Y-%m') AS 월, COUNT(*) AS 건수, SUM(total_amount) AS 매출 FROM payment GROUP BY 월 ORDER BY 월;
-- [퇴근] 후: 퇴근 시각과 근무 분이 채워짐
SELECT w.log_id, s.name, w.clock_in, w.clock_out, w.work_minutes FROM work_log w JOIN staff s ON s.staff_id = w.staff_id WHERE w.work_date = CURDATE() ORDER BY w.log_id DESC;
