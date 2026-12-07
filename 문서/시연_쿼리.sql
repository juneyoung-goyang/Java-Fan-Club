-- =====================================================================
-- DICE POS 시연 쿼리
-- 쓰는 법: 줄 위에 커서를 두고 Ctrl+Enter (그 줄만 실행)
-- 위쪽 [시연]은 시연 순서대로: ④ 박준영 → ⑤ 서윤채 → ③ 김은별 → ⑥ 김하진 → ② 송하안 → ① 김재민
-- 차례별로 누를 버튼과 할 말은 문서/시연가이드.md
-- 아래쪽 [버튼별]은 시연에 없는 버튼을 눌러 보라고 하실 때: 버튼을 누르고 그 아래 쿼리 실행
-- 거의 다 "최근 것이 맨 위(DESC)"라서 방금 바뀐 줄이 첫 줄에 나온다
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
-- [버튼별] 누르고 바로 확인
-- "[버튼] → 바뀌는 것" 아래 쿼리를 실행하면 방금 바뀐 줄이 맨 위에 나온다
-- =====================================================================

-- ---------------------------------------------------------------------
-- 박준영: 출근 · 메뉴 · 발주
-- ---------------------------------------------------------------------

-- [출근] → work_log 새 줄 (clock_out 비어 있음)
-- [퇴근] → 그 줄의 clock_out, work_minutes 채워짐
SELECT * FROM work_log ORDER BY log_id DESC LIMIT 5;

-- 메뉴 [추가] → 새 줄 / [수정] → 이름·가격·재고 / [품절] 체크 → sold_out 1
SELECT * FROM menu ORDER BY menu_id DESC LIMIT 5;
-- 고친 메뉴를 이름으로 (이름만 바꿔서)
SELECT * FROM menu WHERE name = '딸기스무디';

-- 메뉴 [삭제] → 줄이 없어짐 (빈 결과면 삭제됨)
SELECT * FROM menu WHERE name = '딸기스무디';

-- [발주 요청] → purchase_order '요청' + 상세 줄
-- [입고 처리] → '입고', receive_date + 메뉴 재고 또는 게임 수량 증가
-- [발주 취소] → '취소'
SELECT * FROM purchase_order ORDER BY po_id DESC LIMIT 5;
SELECT * FROM purchase_order_detail ORDER BY po_detail_id DESC LIMIT 5;

-- ---------------------------------------------------------------------
-- 서윤채: 테이블 · 요금 · 이용
-- ---------------------------------------------------------------------

-- 테이블 [추가] / [수정] / [삭제] / 사용 여부 체크 → is_active 1·0
SELECT * FROM cafe_table ORDER BY table_no;

-- 요금 [등록] / [수정] / [삭제]
SELECT * FROM fee_setting ORDER BY apply_date DESC, fee_id DESC;

-- [이용 시작] → table_usage 새 줄 '이용중', end_time 비어 있음
-- [결제하기] 끝나면 → '결제완료', end_time 채워짐
SELECT * FROM table_usage ORDER BY usage_id DESC LIMIT 5;

-- 지금 이용 중인 룸만
SELECT * FROM table_usage WHERE status = '이용중';

-- ---------------------------------------------------------------------
-- 김은별: 게임 · 대여·예약 · 추천
-- ---------------------------------------------------------------------

-- 게임 [등록] → 새 줄 / [수정] / [폐기 처리] → stock 감소
SELECT * FROM game ORDER BY game_id DESC LIMIT 5;
-- 고친 게임을 이름으로 (이름만 바꿔서)
SELECT * FROM game WHERE name = '스플렌더';

-- [대여] → 남은 게 있으면 '대여중', 없으면 '예약'
-- [반납] → '반납', return_time + 기다리던 예약이 '호출'로 바뀜
-- [전달 완료] → '호출' → '대여중'
-- [예약 취소] → '취소'
SELECT * FROM game_rental ORDER BY rental_id DESC LIMIT 5;

-- 키오스크 [추천받기] → recommend 새 줄 (chosen 0)
-- [이 게임 할래요] → chosen 1 + game_rental 새 줄
SELECT * FROM recommend ORDER BY rec_id DESC LIMIT 6;

-- ---------------------------------------------------------------------
-- 김하진: 주문
-- ---------------------------------------------------------------------

-- POS [주문] / 키오스크 [주문하기] → orders 새 줄 '조리중' + order_detail + 메뉴 재고 감소
SELECT * FROM orders ORDER BY order_id DESC LIMIT 5;
SELECT * FROM order_detail ORDER BY order_detail_id DESC LIMIT 5;

-- 주문한 메뉴의 재고가 줄었는지 (이름만 바꿔서)
SELECT menu_id, name, stock, sold_out FROM menu WHERE name = '아메리카노';

-- 수량 [-] [+] → order_detail qty·subtotal, orders total_amount
-- [빼기] / [전체 취소] → order_detail 줄 삭제 + 재고 되돌림 (상세가 다 빠지면 orders 줄도 삭제)
SELECT * FROM order_detail ORDER BY order_detail_id DESC LIMIT 5;
SELECT * FROM orders ORDER BY order_id DESC LIMIT 5;

-- [호출 (조리완료)] → orders status '조리중' → '조리완료'
SELECT order_id, usage_id, channel, status FROM orders ORDER BY order_id DESC LIMIT 5;

-- ---------------------------------------------------------------------
-- 송하안: 회원 · 결제
-- ---------------------------------------------------------------------

-- 회원 [등록] → 새 줄 (등급 '일반', 포인트 0, 가입일 오늘)
-- 회원 [수정] → 이름·전화·성별
SELECT * FROM member ORDER BY member_id DESC LIMIT 5;

-- 회원 [삭제] → 줄이 없어지고, 그 회원의 결제는 member_id가 NULL(비회원)로
SELECT * FROM member ORDER BY member_id DESC LIMIT 5;
SELECT pay_id, member_id, total_amount FROM payment WHERE member_id IS NULL ORDER BY pay_id DESC LIMIT 5;

-- [결제하기] → 4개 테이블이 한 번에 바뀜
SELECT * FROM payment ORDER BY pay_id DESC LIMIT 3;                    -- 결제 새 줄
SELECT * FROM payment_detail ORDER BY pay_detail_id DESC LIMIT 5;      -- 이용료 + 메뉴 줄
SELECT * FROM member WHERE phone3 = '5678';                            -- 포인트·등급
SELECT * FROM table_usage ORDER BY usage_id DESC LIMIT 3;              -- '결제완료'
SELECT * FROM game_rental ORDER BY rental_id DESC LIMIT 3;             -- 남은 예약 '취소'

-- ---------------------------------------------------------------------
-- 김재민: 직원 · 근무 · 급여
-- ---------------------------------------------------------------------

-- 직원 [추가] → 새 줄 (password는 64자 해시, salt 함께)
-- 직원 [변경] → 바꾼 칸 / [퇴사 처리] → status '퇴사' / [메모 보기]에서 저장 → memo
SELECT staff_id, login_id, name, role, emp_type, hourly_wage, monthly_pay, work_days, status, memo, password, salt
FROM staff ORDER BY staff_id DESC LIMIT 5;

-- [출근] / [퇴근] → work_log
-- [시간 수정] → clock_in·clock_out·work_minutes, note에 고친 사유
-- [기록 삭제] → 줄이 없어짐
SELECT * FROM work_log ORDER BY log_id DESC LIMIT 5;

-- [급여 확정] → salary 새 줄 '미지급'
-- [지급 완료 처리] → '지급완료', pay_date 오늘
SELECT * FROM salary ORDER BY salary_id DESC LIMIT 5;

-- 매출은 버튼으로 바뀌지 않고 결제에서 계산: 결제한 뒤 이 달 매출이 늘었는지
SELECT DATE_FORMAT(pay_time, '%Y-%m') AS 월, COUNT(*) AS 건수, SUM(total_amount) AS 매출 FROM payment GROUP BY 월 ORDER BY 월;
