-- =====================================================================
-- DICE POS 시연 쿼리
-- 쓰는 법: 줄 위에 커서를 두고 Ctrl+Enter (그 줄만 실행)
-- 위쪽 [시연]은 시연 순서대로, 아래쪽 [질문 대비]는 교수님이 물어보시면 실행
-- 샘플 데이터에는 발주·급여·추천·대여 기록이 없다. 시연에서 버튼을 누른 뒤에 줄이 생긴다
-- "0줄이어야 정상"이라고 적힌 확인 쿼리는 결과가 비어 있는 것이 맞다
-- =====================================================================
USE dicepos;


-- =====================================================================
-- [시연] 시연 진행 순서대로
-- =====================================================================

-- 박준영
SELECT * FROM work_log ORDER BY log_id DESC;
SELECT * FROM menu ORDER BY menu_id DESC;
SELECT * FROM menu WHERE name = '아메리카노';
SELECT * FROM purchase_order ORDER BY po_id DESC;
SELECT * FROM menu WHERE name = '츄러스';

-- 서윤채
SELECT * FROM cafe_table;
SELECT * FROM fee_setting ORDER BY apply_date DESC;
SELECT * FROM table_usage ORDER BY usage_id DESC;

-- 김은별
SELECT * FROM recommend ORDER BY rec_id DESC;
SELECT * FROM game_rental ORDER BY rental_id DESC;
SELECT * FROM game ORDER BY game_id DESC;   -- 새로 추가된 게임 보기

-- 김하진
SELECT menu_id, name, stock, sold_out FROM menu WHERE category = '식사';
SELECT * FROM orders ORDER BY order_id DESC;
SELECT * FROM order_detail ORDER BY order_detail_id DESC;

-- 송하안
SELECT * FROM payment ORDER BY pay_id DESC;
SELECT * FROM member WHERE phone3 = '5678';
SELECT * FROM payment_detail ORDER BY pay_detail_id DESC;
SELECT * FROM table_usage ORDER BY usage_id DESC;
SELECT * FROM member ORDER BY member_id DESC;

-- 김재민
SELECT staff_id, name, login_id, password, salt, role, status FROM staff ORDER BY staff_id DESC;
SELECT * FROM work_log ORDER BY log_id DESC;
SELECT * FROM salary ORDER BY salary_id DESC;
SELECT DATE_FORMAT(pay_time, '%Y-%m') AS 월, COUNT(*) AS 건수, SUM(total_amount) AS 매출 FROM payment GROUP BY 월 ORDER BY 월;


-- =====================================================================
-- [질문 대비] 공통: DB 구조
-- =====================================================================

-- 테이블 17개 목록
SHOW TABLES;

-- 테이블마다 설명(COMMENT)과 줄 수
SELECT table_name AS 테이블, table_comment AS 설명, table_rows AS 대략_줄수
FROM information_schema.tables WHERE table_schema = 'dicepos' ORDER BY table_name;

-- 테이블 한 개의 칸 구조 (테이블 이름만 바꿔서)
DESC payment;
SHOW FULL COLUMNS FROM payment;     -- 칸마다 설명(COMMENT)까지
SHOW CREATE TABLE payment;          -- CREATE 문 그대로

-- 외래키 전체: 어느 칸이 어느 테이블을 가리키는지, 지울 때 규칙
SELECT k.table_name AS 테이블, k.column_name AS 칸, k.referenced_table_name AS 참조_테이블,
       k.referenced_column_name AS 참조_칸, r.delete_rule AS 삭제_규칙
FROM information_schema.key_column_usage k
JOIN information_schema.referential_constraints r
  ON r.constraint_schema = k.constraint_schema AND r.constraint_name = k.constraint_name
WHERE k.table_schema = 'dicepos'
ORDER BY k.table_name, k.column_name;

-- UNIQUE(중복 불가) 칸 전체
SELECT table_name AS 테이블, index_name AS 이름, GROUP_CONCAT(column_name ORDER BY seq_in_index) AS 칸
FROM information_schema.statistics
WHERE table_schema = 'dicepos' AND non_unique = 0 AND index_name <> 'PRIMARY'
GROUP BY table_name, index_name ORDER BY table_name;

-- 테이블마다 실제 줄 수 (정확한 값)
SELECT 'staff' AS 테이블, COUNT(*) AS 줄수 FROM staff
UNION ALL SELECT 'member', COUNT(*) FROM member
UNION ALL SELECT 'cafe_table', COUNT(*) FROM cafe_table
UNION ALL SELECT 'fee_setting', COUNT(*) FROM fee_setting
UNION ALL SELECT 'menu', COUNT(*) FROM menu
UNION ALL SELECT 'game', COUNT(*) FROM game
UNION ALL SELECT 'table_usage', COUNT(*) FROM table_usage
UNION ALL SELECT 'work_log', COUNT(*) FROM work_log
UNION ALL SELECT 'salary', COUNT(*) FROM salary
UNION ALL SELECT 'payment', COUNT(*) FROM payment
UNION ALL SELECT 'payment_detail', COUNT(*) FROM payment_detail
UNION ALL SELECT 'orders', COUNT(*) FROM orders
UNION ALL SELECT 'order_detail', COUNT(*) FROM order_detail
UNION ALL SELECT 'purchase_order', COUNT(*) FROM purchase_order
UNION ALL SELECT 'purchase_order_detail', COUNT(*) FROM purchase_order_detail
UNION ALL SELECT 'recommend', COUNT(*) FROM recommend
UNION ALL SELECT 'game_rental', COUNT(*) FROM game_rental;

-- 손님 한 팀의 흐름 전체: 이용 → 주문 → 결제 (가장 최근 이용 건)
SELECT u.usage_id, t.table_name AS 룸, COALESCE(m.name, '비회원') AS 회원, u.people AS 인원,
       u.start_time AS 입장, u.end_time AS 퇴장, u.status AS 이용_상태,
       (SELECT COUNT(*) FROM orders o WHERE o.usage_id = u.usage_id) AS 주문_수,
       p.pay_id AS 결제_번호, p.total_amount AS 결제_금액
FROM table_usage u
JOIN cafe_table t ON t.table_no = u.table_no
LEFT JOIN member m ON m.member_id = u.member_id
LEFT JOIN payment p ON p.usage_id = u.usage_id
ORDER BY u.usage_id DESC LIMIT 5;


-- =====================================================================
-- [질문 대비] 박준영: 메뉴 · 발주
-- =====================================================================

-- 분류별 메뉴 수 (음료 18, 간식 16, 식사 16)
SELECT category AS 분류, COUNT(*) AS 메뉴_수 FROM menu GROUP BY category;

-- 품절이거나 재고가 적은 메뉴
SELECT menu_id, name, category, stock, sold_out FROM menu WHERE sold_out = 1 OR stock <= 5 ORDER BY stock;

-- 발주 한 건의 상세 (메뉴·보드게임 이름까지)
SELECT d.po_id, d.item_type AS 구분, COALESCE(m.name, g.name) AS 품목, d.qty AS 수량, d.unit_cost AS 매입_단가, d.amount AS 금액
FROM purchase_order_detail d
LEFT JOIN menu m ON m.menu_id = d.menu_id
LEFT JOIN game g ON g.game_id = d.game_id
ORDER BY d.po_detail_id DESC;

-- 발주 상태별 건수와 금액
SELECT status AS 상태, COUNT(*) AS 건수, SUM(total_amount) AS 금액 FROM purchase_order GROUP BY status;

-- 메뉴를 삭제할 수 없는 이유: 주문·결제·발주에 남아 있는 기록 수 (아메리카노)
SELECT
  (SELECT COUNT(*) FROM order_detail WHERE menu_id = m.menu_id) AS 주문_기록,
  (SELECT COUNT(*) FROM payment_detail WHERE menu_id = m.menu_id) AS 결제_기록,
  (SELECT COUNT(*) FROM purchase_order_detail WHERE menu_id = m.menu_id) AS 발주_기록
FROM menu m WHERE m.name = '아메리카노';


-- =====================================================================
-- [질문 대비] 서윤채: 테이블 · 이용 · 요금
-- =====================================================================

-- 지금 이용 중인 룸
SELECT u.usage_id, t.table_name, u.people, u.start_time,
       TIMESTAMPDIFF(MINUTE, u.start_time, NOW()) AS 이용_분
FROM table_usage u JOIN cafe_table t ON t.table_no = u.table_no
WHERE u.status = '이용중';

-- 지금 적용 중인 요금 (적용 시작일이 오늘 이전인 것 중 가장 최근)
SELECT * FROM fee_setting WHERE apply_date <= CURDATE() ORDER BY apply_date DESC, fee_id DESC LIMIT 1;

-- 룸별 이용 횟수 (룸을 삭제하지 못하는 이유)
SELECT t.table_no, t.table_name, t.capacity, t.is_active, COUNT(u.usage_id) AS 이용_횟수
FROM cafe_table t LEFT JOIN table_usage u ON u.table_no = t.table_no
GROUP BY t.table_no, t.table_name, t.capacity, t.is_active ORDER BY t.table_no;

-- 평균 이용 시간(분)과 평균 인원
SELECT ROUND(AVG(TIMESTAMPDIFF(MINUTE, start_time, end_time))) AS 평균_이용_분, ROUND(AVG(people), 1) AS 평균_인원
FROM table_usage WHERE end_time IS NOT NULL;


-- =====================================================================
-- [질문 대비] 김은별: 보드게임 · 대여·예약 · 추천
-- =====================================================================

-- 장르별 게임 수와 보유 수량
SELECT genre AS 장르, COUNT(*) AS 게임_수, SUM(stock) AS 보유_수량 FROM game GROUP BY genre;

-- 대여·예약 상태별 건수 (예약 / 호출 / 대여중 / 반납 / 취소)
SELECT status AS 상태, COUNT(*) AS 건수 FROM game_rental GROUP BY status;

-- 대여·예약 기록에 게임 이름과 룸 붙여 보기
SELECT r.rental_id, g.name AS 게임, t.table_name AS 룸, r.status, r.request_time, r.start_time, r.return_time
FROM game_rental r
JOIN game g ON g.game_id = r.game_id
JOIN table_usage u ON u.usage_id = r.usage_id
JOIN cafe_table t ON t.table_no = u.table_no
ORDER BY r.rental_id DESC;

-- 지금 빌려 간 수량과 남은 수량
SELECT g.game_id, g.name, g.stock AS 보유,
       SUM(r.status = '대여중') AS 대여중,
       g.stock - SUM(r.status = '대여중') AS 남은_수량
FROM game g LEFT JOIN game_rental r ON r.game_id = g.game_id
GROUP BY g.game_id, g.name, g.stock ORDER BY 대여중 DESC, g.game_id LIMIT 10;

-- 키오스크 추천과 같은 조건 (4명, 난이도 3 이하, 장르 전체)
SELECT name, genre, min_player, max_player, difficulty, play_min, stock FROM game
WHERE stock >= 1 AND min_player <= 4 AND max_player >= 4 AND difficulty <= 3
ORDER BY difficulty DESC, name LIMIT 6;

-- 추천 기록에 게임 이름, 손님이 골랐는지
SELECT r.rec_id, r.usage_id, g.name AS 게임, r.rec_time, r.chosen AS 골랐음
FROM recommend r JOIN game g ON g.game_id = r.game_id ORDER BY r.rec_id DESC;


-- =====================================================================
-- [질문 대비] 김하진: 주문
-- =====================================================================

-- 지금 조리중인 주문 (POS 위 [조리중 주문 n건]과 같은 수)
SELECT COUNT(*) AS 조리중 FROM orders WHERE status = '조리중';

-- 주문 상세에 메뉴 이름 붙여 보기 (가장 최근 주문)
SELECT o.order_id, o.channel AS 경로, o.status, d.menu_id, m.name AS 메뉴, d.qty, d.unit_price, d.subtotal
FROM orders o
JOIN order_detail d ON d.order_id = o.order_id
JOIN menu m ON m.menu_id = d.menu_id
ORDER BY o.order_id DESC, d.order_detail_id LIMIT 10;

-- 주문 금액 = 상세 소계의 합인지 확인 (안 맞는 주문이 0줄이어야 정상)
SELECT o.order_id, o.total_amount, SUM(d.subtotal) AS 상세_합
FROM orders o JOIN order_detail d ON d.order_id = o.order_id
GROUP BY o.order_id, o.total_amount HAVING o.total_amount <> SUM(d.subtotal);

-- POS 주문과 키오스크 주문 비율
SELECT channel AS 경로, COUNT(*) AS 건수, SUM(total_amount) AS 금액 FROM orders GROUP BY channel;

-- 많이 팔린 메뉴 TOP 10
SELECT m.name, SUM(d.qty) AS 판매_수량, SUM(d.subtotal) AS 판매_금액
FROM order_detail d JOIN menu m ON m.menu_id = d.menu_id
GROUP BY m.menu_id, m.name ORDER BY 판매_수량 DESC LIMIT 10;


-- =====================================================================
-- [질문 대비] 송하안: 회원 · 결제
-- =====================================================================

-- 등급별 회원 수와 평균 포인트
SELECT grade AS 등급, COUNT(*) AS 회원_수, ROUND(AVG(point)) AS 평균_포인트 FROM member GROUP BY grade;

-- 회원별 누적 결제 (등급 기준: 10만 실버, 30만 골드)
SELECT m.member_id, m.name, m.grade, m.point, COALESCE(SUM(p.total_amount), 0) AS 누적_결제
FROM member m LEFT JOIN payment p ON p.member_id = m.member_id
GROUP BY m.member_id, m.name, m.grade, m.point ORDER BY 누적_결제 DESC LIMIT 10;

-- 결제 금액 = 카드 + 현금 + 포인트 인지 확인 (안 맞는 결제가 0줄이어야 정상)
SELECT pay_id, total_amount, card_amount, cash_amount, point_amount FROM payment
WHERE total_amount <> card_amount + cash_amount + point_amount;

-- 결제 한 건의 상세 (이용료 + 메뉴, 가장 최근 결제)
SELECT d.pay_id, d.item_type AS 구분, COALESCE(m.name, '이용료') AS 항목, d.qty, d.unit_price, d.subtotal
FROM payment_detail d LEFT JOIN menu m ON m.menu_id = d.menu_id
WHERE d.pay_id = (SELECT MAX(pay_id) FROM payment);

-- 결제 수단별 합계
SELECT SUM(card_amount) AS 카드, SUM(cash_amount) AS 현금, SUM(point_amount) AS 포인트, SUM(earn_point) AS 적립
FROM payment;

-- 비회원 결제 수 (회원을 지우면 member_id가 NULL로 바뀜)
SELECT COUNT(*) AS 비회원_결제 FROM payment WHERE member_id IS NULL;


-- =====================================================================
-- [질문 대비] 김재민: 직원 · 근무 · 급여 · 매출
-- =====================================================================

-- 지금 근무 중인 직원 (퇴근을 안 찍은 기록)
SELECT s.staff_id, s.name, w.clock_in FROM work_log w JOIN staff s ON s.staff_id = w.staff_id
WHERE w.clock_out IS NULL;

-- 재직 / 퇴사, 정규직 / 시간제 인원
SELECT status AS 상태, emp_type AS 고용_형태, COUNT(*) AS 인원 FROM staff GROUP BY status, emp_type;

-- 직원별 한 달 근무 시간 (급여 화면의 누적 근무시간과 같음, 샘플 근무 기록은 2026-11)
SELECT s.name, s.emp_type, SUM(w.work_minutes) AS 근무_분, ROUND(SUM(w.work_minutes) / 60, 1) AS 근무_시간
FROM work_log w JOIN staff s ON s.staff_id = w.staff_id
WHERE DATE_FORMAT(w.work_date, '%Y-%m') = '2026-11'
GROUP BY s.staff_id, s.name, s.emp_type;

-- 관리자가 시간을 고친 기록 (사유가 있는 줄)
SELECT w.log_id, s.name, w.work_date, w.clock_in, w.clock_out, w.note
FROM work_log w JOIN staff s ON s.staff_id = w.staff_id WHERE w.note IS NOT NULL;

-- 급여 기록에 직원 이름 붙여 보기
SELECT y.salary_id, s.name, y.pay_month, y.work_minutes, y.base_amount, y.extra_amount, y.total_pay, y.status, y.pay_date
FROM salary y JOIN staff s ON s.staff_id = y.staff_id ORDER BY y.pay_month DESC, s.name;

-- 일별 매출 (매출 관리 화면의 일별과 같은 SQL)
SELECT DATE_FORMAT(pay_time, '%Y-%m-%d') AS 날짜, COUNT(*) AS 건수, SUM(total_amount) AS 매출
FROM payment GROUP BY 날짜 ORDER BY 날짜 DESC LIMIT 14;

-- 이용료 / 메뉴 매출 비율 (매출 관리 화면 아래 비율)
SELECT item_type AS 구분, SUM(subtotal) AS 금액 FROM payment_detail GROUP BY item_type;

-- 비밀번호가 해시로 저장된 것 보여 주기 (64자, 같은 비밀번호라도 솔트가 달라 값이 다름)
SELECT login_id, LENGTH(password) AS 해시_길이, salt, password FROM staff WHERE login_id IN ('admin', 'seoyeon');
