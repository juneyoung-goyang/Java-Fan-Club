-- =========================================================
-- 다이스 POS (dicepos) DB 생성 스크립트 — MySQL 8.0
-- 피드백 반영 수정본 계획서의 17개 테이블과 같은 구조
-- 실행: MySQL Workbench에서 이 파일을 열고 전체 실행(번개 아이콘)
-- =========================================================
DROP DATABASE IF EXISTS dicepos;
CREATE DATABASE dicepos DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE dicepos;

-- staff (직원) : 담당 ①
CREATE TABLE staff (
  staff_id         INT           NOT NULL AUTO_INCREMENT COMMENT '직원 번호',
  login_id         VARCHAR(20)   NOT NULL COMMENT '아이디 (중복 불가)',
  password         VARCHAR(64)   NOT NULL COMMENT '비밀번호 해시 (솔트를 붙여 SHA-256으로 바꾼 64자 값)',
  salt             VARCHAR(32)   NOT NULL COMMENT '솔트 (직원마다 만든 무작위 값, 해시할 때 비밀번호에 붙임)',
  name             VARCHAR(20)   NOT NULL COMMENT '이름',
  phone1           VARCHAR(3)    NOT NULL COMMENT '전화번호 1',
  phone2           VARCHAR(4)    NOT NULL COMMENT '전화번호 2',
  phone3           VARCHAR(4)    NOT NULL COMMENT '전화번호 3',
  role             VARCHAR(10)   NOT NULL DEFAULT '직원' COMMENT '권한 (관리자 / 직원). 관리자만 관리자 화면을 열 수 있음',
  emp_type         VARCHAR(10)   NOT NULL COMMENT '고용 형태 (정규직 / 시간제)',
  hourly_wage      INT           COMMENT '시급 (시간제만 입력, 나머지는 NULL)',
  monthly_pay      INT           COMMENT '월 기본급 (정규직만 입력)',
  hire_date        DATE          NOT NULL COMMENT '입사일',
  work_days        VARCHAR(20)   COMMENT '근무 요일 (예: 월,수,금, 선택 입력)',
  status           VARCHAR(10)   NOT NULL DEFAULT '재직' COMMENT '재직 상태 (재직 / 퇴사)',
  address          VARCHAR(100)  COMMENT '주소 (선택 입력)',
  work_time        VARCHAR(20)   COMMENT '기본 근무 시간대 (예: 09:00~18:00, 선택 입력)',
  memo             VARCHAR(500)  COMMENT '직원 메모 (선택 입력)',
  PRIMARY KEY (staff_id),
  UNIQUE (login_id)
) COMMENT '직원';

-- member (회원) : 담당 ②
CREATE TABLE member (
  member_id        INT           NOT NULL AUTO_INCREMENT COMMENT '회원 번호',
  name             VARCHAR(20)   NOT NULL COMMENT '이름',
  phone1           VARCHAR(3)    NOT NULL COMMENT '전화번호 1',
  phone2           VARCHAR(4)    NOT NULL COMMENT '전화번호 2',
  phone3           VARCHAR(4)    NOT NULL COMMENT '전화번호 3',
  gender           CHAR(1)       NOT NULL COMMENT '성별 (M / F)',
  grade            VARCHAR(10)   NOT NULL DEFAULT '일반' COMMENT '등급 (일반 / 실버 / 골드), 결제할 때 자동 변경',
  point            INT           NOT NULL DEFAULT 0 COMMENT '보유 포인트, 기본값 0',
  join_date        DATE          NOT NULL COMMENT '가입일',
  PRIMARY KEY (member_id),
  UNIQUE (phone1, phone2, phone3)
) COMMENT '회원';

-- cafe_table (카페 테이블) : 담당 ⑤
CREATE TABLE cafe_table (
  table_no         INT           NOT NULL COMMENT '테이블 번호',
  table_name       VARCHAR(10)   NOT NULL COMMENT '표시 이름 (예: Room 17)',
  capacity         INT           NOT NULL COMMENT '정원 (처음 등록·공사 시에만 수정, 인원 초과 검사)',
  is_active        TINYINT(1)    NOT NULL DEFAULT 1 COMMENT '사용 여부 (1 사용가능 / 0 사용불가: 수리 등)',
  PRIMARY KEY (table_no),
  UNIQUE (table_name)
) COMMENT '카페 테이블';

-- fee_setting (이용 요금 설정) : 담당 ⑤
CREATE TABLE fee_setting (
  fee_id           INT           NOT NULL AUTO_INCREMENT COMMENT '요금 번호',
  base_minutes     INT           NOT NULL COMMENT '기본 시간(분)',
  base_price       INT           NOT NULL COMMENT '1인 기본요금',
  extra_unit       INT           NOT NULL COMMENT '추가 요금 단위(분)',
  extra_price      INT           NOT NULL COMMENT '1인 추가요금',
  apply_date       DATE          NOT NULL COMMENT '적용 시작일',
  PRIMARY KEY (fee_id)
) COMMENT '이용 요금 설정';

-- menu (메뉴) : 담당 ④
CREATE TABLE menu (
  menu_id          INT           NOT NULL AUTO_INCREMENT COMMENT '메뉴 번호',
  name             VARCHAR(30)   NOT NULL COMMENT '메뉴 이름 (중복 불가)',
  category         VARCHAR(10)   NOT NULL COMMENT '분류 (음료 / 간식 / 식사)',
  price            INT           NOT NULL COMMENT '판매 가격',
  stock            INT           NOT NULL DEFAULT 0 COMMENT '재고 수량, 기본값 0',
  sold_out         TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '품절 여부 (1이면 주문 불가)',
  PRIMARY KEY (menu_id),
  UNIQUE (name)
) COMMENT '메뉴';

-- game (보드게임) : 담당 ③
CREATE TABLE game (
  game_id          INT           NOT NULL AUTO_INCREMENT COMMENT '게임 번호',
  name             VARCHAR(50)   NOT NULL COMMENT '게임 이름',
  genre            VARCHAR(10)   NOT NULL COMMENT '장르 (파티 / 가족 / 전략 / 추리 / 카드)',
  min_player       INT           NOT NULL COMMENT '최소 인원',
  max_player       INT           NOT NULL COMMENT '최대 인원',
  difficulty       INT           NOT NULL COMMENT '난이도 1~5 (★로 표시)',
  play_min         INT           NOT NULL COMMENT '평균 플레이 시간(분)',
  stock            INT           NOT NULL DEFAULT 0 COMMENT '보유 수량, 기본값 0 (입고하면 증가, 폐기하면 감소)',
  location         VARCHAR(10)   COMMENT '진열 위치 (예: A-1)',
  PRIMARY KEY (game_id),
  UNIQUE (name)
) COMMENT '보드게임';

-- table_usage (테이블 이용) : 담당 ⑤
CREATE TABLE table_usage (
  usage_id         INT           NOT NULL AUTO_INCREMENT COMMENT '이용 번호',
  table_no         INT           NOT NULL COMMENT '이용한 테이블',
  member_id        INT           COMMENT '회원 번호 (비회원은 NULL)',
  people           INT           NOT NULL COMMENT '이용 인원',
  start_time       DATETIME      NOT NULL COMMENT '입장 시각',
  end_time         DATETIME      COMMENT '퇴장 시각 (이용 중이면 NULL)',
  status           VARCHAR(10)   NOT NULL DEFAULT '이용중' COMMENT '상태 (이용중 / 결제완료)',
  PRIMARY KEY (usage_id),
  FOREIGN KEY (table_no) REFERENCES cafe_table(table_no),
  FOREIGN KEY (member_id) REFERENCES member(member_id) ON DELETE SET NULL
) COMMENT '테이블 이용';

-- work_log (근무 기록) : 담당 ①
CREATE TABLE work_log (
  log_id           INT           NOT NULL AUTO_INCREMENT COMMENT '근무 기록 번호',
  staff_id         INT           NOT NULL COMMENT '근무한 직원',
  work_date        DATE          NOT NULL COMMENT '근무 날짜',
  clock_in         DATETIME      NOT NULL COMMENT '출근 시각',
  clock_out        DATETIME      COMMENT '퇴근 시각 (근무 중이면 NULL)',
  work_minutes     INT           COMMENT '그날 실근무 시간(분) = 퇴근 − 출근 − 휴게. 퇴근할 때 계산해서 저장',
  note             VARCHAR(100)  COMMENT '비고 (관리자가 시간을 고친 경우 그 사유)',
  PRIMARY KEY (log_id),
  FOREIGN KEY (staff_id) REFERENCES staff(staff_id)
) COMMENT '근무 기록';

-- salary (급여) : 담당 ①
CREATE TABLE salary (
  salary_id        INT           NOT NULL AUTO_INCREMENT COMMENT '급여 번호',
  staff_id         INT           NOT NULL COMMENT '급여를 받는 직원',
  pay_month        CHAR(7)       NOT NULL COMMENT '급여 월 (예: 2026-11). 같은 달 중복 확정 불가',
  work_minutes     INT           NOT NULL COMMENT '그 달 누적 근무시간(분) = work_log 합계',
  base_amount      INT           NOT NULL COMMENT '기본 급여 (시간제: 누적 시간 × 시급, 정규직: 월 기본급)',
  extra_amount     INT           NOT NULL DEFAULT 0 COMMENT '추가 수당 (주휴수당 등, 관리자 입력, 기본값 0)',
  total_pay        INT           NOT NULL COMMENT '지급액 (base_amount + extra_amount)',
  status           VARCHAR(10)   NOT NULL DEFAULT '미지급' COMMENT '지급 상태 (미지급 / 지급완료)',
  pay_date         DATE          COMMENT '지급일 (지급 전이면 NULL)',
  PRIMARY KEY (salary_id),
  FOREIGN KEY (staff_id) REFERENCES staff(staff_id),
  UNIQUE (staff_id, pay_month)
) COMMENT '급여';

-- payment (결제) : 담당 ②
CREATE TABLE payment (
  pay_id           INT           NOT NULL AUTO_INCREMENT COMMENT '결제 번호',
  usage_id         INT           NOT NULL COMMENT '결제한 테이블 이용 건 (한 이용 건은 한 번만 결제)',
  staff_id         INT           COMMENT '결제를 처리한 직원',
  member_id        INT           COMMENT '결제한 회원 (비회원은 NULL)',
  pay_time         DATETIME      NOT NULL COMMENT '결제 일시 (연월일 시분초)',
  total_amount     INT           NOT NULL COMMENT '총 결제 금액 (= 결제 상세 소계의 합)',
  card_amount      INT           NOT NULL DEFAULT 0 COMMENT '카드 결제 금액',
  cash_amount      INT           NOT NULL DEFAULT 0 COMMENT '현금 결제 금액',
  point_amount     INT           NOT NULL DEFAULT 0 COMMENT '포인트 결제 금액 (사용한 포인트)',
  earn_point       INT           NOT NULL DEFAULT 0 COMMENT '이번 결제로 적립한 포인트 (비회원은 0)',
  PRIMARY KEY (pay_id),
  FOREIGN KEY (usage_id) REFERENCES table_usage(usage_id),
  UNIQUE (usage_id),
  FOREIGN KEY (staff_id) REFERENCES staff(staff_id) ON DELETE SET NULL,
  FOREIGN KEY (member_id) REFERENCES member(member_id) ON DELETE SET NULL
) COMMENT '결제';

-- payment_detail (결제 상세) : 담당 ②
CREATE TABLE payment_detail (
  pay_detail_id    INT           NOT NULL AUTO_INCREMENT COMMENT '결제 상세 번호',
  pay_id           INT           NOT NULL COMMENT '어느 결제의 상세인지',
  item_type        VARCHAR(10)   NOT NULL COMMENT '항목 구분 (이용료 / 메뉴)',
  menu_id          INT           COMMENT '상품(메뉴) 번호. 이용료 줄은 NULL',
  qty              INT           NOT NULL COMMENT '구매 수량 (이용료 줄은 이용 인원)',
  unit_price       INT           NOT NULL COMMENT '구매 단가 (메뉴는 주문 상세의 주문 당시 단가, 이용료는 1인 요금)',
  subtotal         INT           NOT NULL COMMENT '상품별 결제 금액 소계 (qty × unit_price)',
  PRIMARY KEY (pay_detail_id),
  FOREIGN KEY (pay_id) REFERENCES payment(pay_id) ON DELETE CASCADE,
  FOREIGN KEY (menu_id) REFERENCES menu(menu_id)
) COMMENT '결제 상세';

-- orders (주문) : 담당 ⑥
CREATE TABLE orders (
  order_id         INT           NOT NULL AUTO_INCREMENT COMMENT '주문 번호',
  usage_id         INT           NOT NULL COMMENT '어느 테이블 이용 건의 주문인지 (후불제)',
  staff_id         INT           COMMENT '주문을 받은 직원 (키오스크 주문은 NULL)',
  channel          VARCHAR(10)   NOT NULL COMMENT '주문 경로 (POS / 키오스크)',
  order_time       DATETIME      NOT NULL COMMENT '주문 일시',
  total_amount     INT           NOT NULL DEFAULT 0 COMMENT '주문 금액 합계 (= 주문 상세 소계의 합)',
  status           VARCHAR(10)   NOT NULL DEFAULT '조리중' COMMENT '상태 (조리중 / 조리완료). 주문하면 ''조리중'', 직원이 [호출]하면 ''조리완료''',
  PRIMARY KEY (order_id),
  FOREIGN KEY (usage_id) REFERENCES table_usage(usage_id),
  FOREIGN KEY (staff_id) REFERENCES staff(staff_id) ON DELETE SET NULL
) COMMENT '주문';

-- order_detail (주문 상세) : 담당 ⑥
CREATE TABLE order_detail (
  order_detail_id  INT           NOT NULL AUTO_INCREMENT COMMENT '주문 상세 번호',
  order_id         INT           NOT NULL COMMENT '어느 주문의 상세인지',
  menu_id          INT           NOT NULL COMMENT '주문한 메뉴',
  qty              INT           NOT NULL COMMENT '주문 수량',
  unit_price       INT           NOT NULL COMMENT '주문 당시 단가 (menu.price에서 불러옴)',
  subtotal         INT           NOT NULL COMMENT '소계 (qty × unit_price)',
  PRIMARY KEY (order_detail_id),
  FOREIGN KEY (order_id) REFERENCES orders(order_id) ON DELETE CASCADE,
  FOREIGN KEY (menu_id) REFERENCES menu(menu_id)
) COMMENT '주문 상세';

-- purchase_order (발주) : 담당 ④
CREATE TABLE purchase_order (
  po_id            INT           NOT NULL AUTO_INCREMENT COMMENT '발주 번호',
  staff_id         INT           COMMENT '발주를 허락한 관리자 (관리자 확인을 통과한 직원 번호)',
  supplier         VARCHAR(30)   COMMENT '거래처 (선택 입력)',
  order_date       DATETIME      NOT NULL COMMENT '발주 일시',
  total_amount     INT           NOT NULL DEFAULT 0 COMMENT '총 발주 금액 (= 발주 상세 금액의 합)',
  status           VARCHAR(10)   NOT NULL DEFAULT '요청' COMMENT '상태 (요청 / 입고 / 취소)',
  receive_date     DATETIME      COMMENT '입고 일시 (입고 전이면 NULL)',
  PRIMARY KEY (po_id),
  FOREIGN KEY (staff_id) REFERENCES staff(staff_id) ON DELETE SET NULL
) COMMENT '발주';

-- purchase_order_detail (발주 상세) : 담당 ④
CREATE TABLE purchase_order_detail (
  po_detail_id     INT           NOT NULL AUTO_INCREMENT COMMENT '발주 상세 번호',
  po_id            INT           NOT NULL COMMENT '어느 발주의 상세인지',
  item_type        VARCHAR(10)   NOT NULL COMMENT '품목 구분 (메뉴 / 보드게임)',
  menu_id          INT           COMMENT '발주한 메뉴 (보드게임이면 NULL)',
  game_id          INT           COMMENT '발주한 보드게임 (메뉴면 NULL)',
  qty              INT           NOT NULL COMMENT '발주 수량',
  unit_cost        INT           NOT NULL COMMENT '매입 단가 (같은 품목의 직전 발주 단가를 불러오고 수정 가능)',
  amount           INT           NOT NULL COMMENT '발주 금액 (qty × unit_cost)',
  PRIMARY KEY (po_detail_id),
  FOREIGN KEY (po_id) REFERENCES purchase_order(po_id) ON DELETE CASCADE,
  FOREIGN KEY (menu_id) REFERENCES menu(menu_id),
  FOREIGN KEY (game_id) REFERENCES game(game_id)
) COMMENT '발주 상세';

-- recommend (게임 추천 기록) : 담당 ③
CREATE TABLE recommend (
  rec_id           INT           NOT NULL AUTO_INCREMENT COMMENT '추천 번호',
  usage_id         INT           NOT NULL COMMENT '추천을 받은 테이블 이용 건',
  member_id        INT           COMMENT '추천받은 회원 (비회원은 NULL)',
  game_id          INT           NOT NULL COMMENT '추천한 게임',
  rec_time         DATETIME      NOT NULL COMMENT '추천한 시각',
  chosen           TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '손님이 이 게임을 골랐는지 (대여 신청·예약하면 1)',
  PRIMARY KEY (rec_id),
  FOREIGN KEY (usage_id) REFERENCES table_usage(usage_id),
  FOREIGN KEY (member_id) REFERENCES member(member_id) ON DELETE SET NULL,
  FOREIGN KEY (game_id) REFERENCES game(game_id)
) COMMENT '게임 추천 기록';

-- game_rental (게임 대여·예약) : 담당 ③
CREATE TABLE game_rental (
  rental_id        INT           NOT NULL AUTO_INCREMENT COMMENT '대여 번호',
  game_id          INT           NOT NULL COMMENT '대여·예약한 게임',
  usage_id         INT           NOT NULL COMMENT '어느 테이블 이용 건인지',
  status           VARCHAR(10)   NOT NULL COMMENT '상태 (예약 / 호출 / 대여중 / 반납 / 취소)',
  request_time     DATETIME      NOT NULL COMMENT '신청 시각 (예약 대기 순서의 기준)',
  start_time       DATETIME      COMMENT '대여 시작 시각 (게임을 받은 시각)',
  return_time      DATETIME      COMMENT '반납 시각 (대여 중이면 NULL)',
  PRIMARY KEY (rental_id),
  FOREIGN KEY (game_id) REFERENCES game(game_id),
  FOREIGN KEY (usage_id) REFERENCES table_usage(usage_id)
) COMMENT '게임 대여·예약';

-- =========================================================
-- 기본 데이터 (2차 회의 반영)
-- 비밀번호는 솔트를 붙여 SHA-256으로 바꾼 값: SHA-256(salt + 비밀번호)
-- 재직 직원 아이디 / 비밀번호 : admin, seoyeon / admin1234 (관리자),  minseo, yoasobi, doyun / staff1234 (직원)
-- 퇴사 직원 15명 (관리자 2명 포함)은 로그인할 수 없다
-- 8~11월 매출과 11월 출퇴근 기록은 sample_data.sql (이 파일 다음에 실행)
-- =========================================================
INSERT INTO staff (login_id, password, salt, name, phone1, phone2, phone3, role, emp_type, hourly_wage, monthly_pay, hire_date, status, work_days, work_time, memo) VALUES
 ('admin', '8410d83080411b4d7765f3e45ba3c23b08edfe3a05feda2e7611fad8273521a6', 'a3f91c0e7b2d4e18', '김지우', '010', '1234', '5678', '관리자', '정규직', NULL, 2600000, '2024-03-02', '재직', '월,화,수,목,금', '10:00~19:00', '매장 총괄. 월말 급여 확정과 발주 승인 담당'),
 ('seoyeon', '289ca15bfaa78d066f0a58a58afc30d91509edf5f685b16fe3a176466f70c726', '5c8e2a9d1f0b7364', '한서연', '010', '5678', '1234', '관리자', '정규직', NULL, 2800000, '2023-07-10', '재직', '수,목,금,토,일', '13:00~22:00', '주말 마감 책임자. 보드게임 신규 입고·룰 숙지 담당'),
 ('minseo', '42c1dec6047f6836d87e8b1cbef8bbf659e0cf8072e2ba3b491813275279a4e9', 'e41d7a0c93b85f26', '박민서', '010', '9876', '5432', '직원', '시간제', 10320, NULL, '2026-08-15', '재직', '월,수,금', '14:00~22:00', '평일 저녁 근무. 키오스크 사용법 안내를 잘함'),
 ('yoasobi', '3d88ba9d312bf8f668d3a074dc4be8051df346c5adda265921f674ba122fc8b8', 'e71b9592244ececa', 'yoasobi', '010', '9090', '1212', '직원', '시간제', 10320, NULL, '2026-11-02', '재직', '화,목,토', '14:00~22:00', '11월 신규 입사. 일본어 가능, 외국인 손님 응대'),
 ('doyun', 'c578794bbdfcfa3f8c2314c06cd13b01c9cd5e90aad9f83bd4571501414d28a1', '3fcb4b70f79a7ffc', '최도윤', '010', '3332', '1365', '직원', '시간제', 10500, NULL, '2025-09-01', '재직', '토,일', '11:00~20:00', '주말 오픈 담당. 전략 게임 룰 설명 가능'),
 ('jihun', 'e2534b2e28ed3b8f1808014a2bbb5ead9717625514f0baf6475f6fceef2164a2', '3bce14ab261db1d4', '이지훈', '010', '3582', '3704', '관리자', '정규직', NULL, 2700000, '2023-04-03', '퇴사', '월,수,금', '10:00~16:00', '2025-02 퇴사 (이직). 전 점장'),
 ('sora', '500b70d3598cae3b1435f90d5a156d6fad52a774934bcb2f90c3c0943aae5d1d', '23eb71643ac5c727', '정소라', '010', '4640', '1626', '관리자', '정규직', NULL, 2650000, '2023-09-18', '퇴사', '월,화,수,목,금', '14:00~22:00', '2025-12 퇴사 (개인 사정). 전 부점장'),
 ('hyunwoo', '17c6eeeaa6415ee883443635e9792c78a18c0f453e401d4227db979a35a2714b', 'a946a04e9ff35ab3', '윤현우', '010', '2792', '5991', '직원', '시간제', 9620, NULL, '2023-06-01', '퇴사', '화,목', '17:00~23:00', '2023-12 퇴사 (학업)'),
 ('yerin', '0a624044d86c81bc6d120447949a35742ed1ad91b328d8e2155b3abfad6af885', '8d8960a39903f4cb', '강예린', '010', '8890', '5128', '직원', '시간제', 9620, NULL, '2023-08-07', '퇴사', '월,화,수,목,금', '11:00~20:00', '2024-02 퇴사 (군 입대)'),
 ('taemin', '6e9e5ab39ecba7d6c88644e475d763aab56f2eff30bc5c93de02d77ca7569f2a', '9476c36e9cfce8d0', '조태민', '010', '6801', '2734', '직원', '시간제', 9620, NULL, '2023-11-20', '퇴사', '금,토,일', '17:00~23:00', '2024-06 퇴사 (계약 기간 종료)'),
 ('chaeyoung', '671490173948f20e21dfcf25da97674b2da43ff87629b34833b27c664e0eef36', '70aaeecb8cef8130', '신채영', '010', '2225', '5354', '직원', '시간제', 9860, NULL, '2024-01-08', '퇴사', '토,일', '14:00~22:00', '2024-08 퇴사 (졸업 후 취업)'),
 ('junseo', 'b592f9096e32caa8bb00a4230a2fe1303bab68dc4afbc05519b75da4b55ae566', '6c903f6be38b01e7', '오준서', '010', '2282', '7554', '직원', '정규직', NULL, 2400000, '2024-02-19', '퇴사', '금,토,일', '17:00~23:00', '2025-01 퇴사 (이직)'),
 ('hayoon', '57efed086df4983f372196ec0169d51809c6372c948c5603e934e50e3d5a0a22', '4e63bdd32d8a1783', '임하윤', '010', '6004', '2971', '직원', '시간제', 9860, NULL, '2024-05-13', '퇴사', '화,목', '11:00~20:00', '2024-12 퇴사 (학업)'),
 ('minjae', '32fc924c4df960345f65732dab2c6831b3bcac5b6fe3716937969cdc81dcf2fc', 'efe29c02a1dade3b', '권민재', '010', '4647', '7508', '직원', '시간제', 9860, NULL, '2024-07-01', '퇴사', '화,목', '14:00~22:00', '2025-03 퇴사 (군 입대)'),
 ('seoa', '8fb114720fb4f9fe212c6074165a4bf9114ef0c6fd6696a61576624b9018359b', '2c080f4b82c8298b', '황서아', '010', '9208', '5420', '직원', '시간제', 9860, NULL, '2024-10-14', '퇴사', '월,화,수,목,금', '11:00~20:00', '2025-05 퇴사 (이사)'),
 ('dohyun', 'c5602eda08075c4ae1af6959600f9d1c8e151e535abb9bad2d4682b3abd2fe1c', '3b9cd8e7d86806e2', '송도현', '010', '9227', '9906', '직원', '시간제', 10030, NULL, '2025-01-06', '퇴사', '금,토,일', '14:00~22:00', '2025-08 퇴사 (개인 사정)'),
 ('eunji', '26b5749ac5bbedd9a03ab0406ae37fa142691c0678e243eb2144128a3b58cb4e', 'fc62516c89bb75e4', '배은지', '010', '9436', '5665', '직원', '시간제', 10030, NULL, '2025-03-24', '퇴사', '월,화,수,목,금', '10:00~16:00', '2025-10 퇴사 (학업)'),
 ('siwoo', 'b115e7a359421d849c5170322aa9af235f9d25590e3d79341008f167a7ba5c8c', '5071e9dd39dad793', '백시우', '010', '2950', '2285', '직원', '정규직', NULL, 2500000, '2025-06-02', '퇴사', '금,토,일', '17:00~23:00', '2026-04 퇴사 (이직)'),
 ('nayeon', '02ef69a9f0bc72af292b69594bbc6b6822d1257e4da45b51afaa6c70f2e4e6ee', '31e0ba0987d85b45', '유나연', '010', '4721', '2684', '직원', '시간제', 10030, NULL, '2025-08-11', '퇴사', '토,일', '11:00~20:00', '2026-06 퇴사 (졸업)'),
 ('gunwoo', '66bc5ecb60081baf8d946ae1cd226c0126491390a9ac00bf53ae213edeb8b051', '1d714b4192bdb2cc', '남건우', '010', '5631', '5008', '직원', '시간제', 10320, NULL, '2026-02-02', '퇴사', '토,일', '11:00~20:00', '2026-09 퇴사 (군 입대)');
INSERT INTO cafe_table (table_no, table_name, capacity, is_active) VALUES
 (1, 'Room 1', 4, 1),
 (2, 'Room 2', 4, 1),
 (3, 'Room 3', 4, 1),
 (4, 'Room 4', 6, 1),
 (5, 'Room 5', 4, 1),
 (6, 'Room 6', 4, 0),
 (7, 'Room 7', 6, 1),
 (8, 'Room 8', 2, 1),
 (9, 'Room 9', 4, 1),
 (10, 'Room 10', 4, 1);
INSERT INTO fee_setting (base_minutes, base_price, extra_unit, extra_price, apply_date) VALUES
 (60, 3000, 10, 500, '2026-08-01'),
 (60, 3500, 10, 500, '2026-11-01');
INSERT INTO menu (name, category, price, stock) VALUES
 ('아메리카노', '음료', 3000, 50),
 ('오렌지주스', '음료', 3000, 30),
 ('콜라', '음료', 2000, 24),
 ('감자칩', '간식', 2500, 20),
 ('츄러스', '간식', 3500, 0),
 ('라면', '식사', 4500, 15),
 ('떡볶이', '식사', 6000, 10),
 ('요거트블루베리모찌', '간식', 4000, 20),
 ('카페라떼', '음료', 3500, 40),
 ('바닐라라떼', '음료', 4000, 30),
 ('카푸치노', '음료', 3500, 30),
 ('아이스티', '음료', 3000, 40),
 ('레몬에이드', '음료', 4000, 25),
 ('자몽에이드', '음료', 4000, 25),
 ('초코라떼', '음료', 4000, 30),
 ('녹차라떼', '음료', 4000, 20),
 ('사이다', '음료', 2000, 24),
 ('팝콘', '간식', 3000, 30),
 ('나쵸', '간식', 4500, 20),
 ('감자튀김', '간식', 4000, 25),
 ('치즈볼', '간식', 4500, 20),
 ('와플', '간식', 5000, 15),
 ('쿠키', '간식', 2500, 30),
 ('핫도그', '간식', 3500, 20),
 ('김밥', '식사', 3500, 20),
 ('치즈라면', '식사', 5000, 15),
 ('짜파게티', '식사', 5000, 15),
 ('김치볶음밥', '식사', 6500, 12),
 ('만두', '식사', 5000, 20),
 ('우동', '식사', 5500, 12),
 ('주먹밥', '식사', 3000, 25),
 ('컵밥', '식사', 6000, 15),
 ('딸기라떼', '음료', 4500, 20),
 ('밀크티', '음료', 4000, 25),
 ('핫초코', '음료', 3500, 30),
 ('유자차', '음료', 3500, 25),
 ('복숭아아이스티', '음료', 3500, 30),
 ('제로콜라', '음료', 2000, 24),
 ('떡꼬치', '간식', 3000, 20),
 ('소떡소떡', '간식', 4000, 20),
 ('붕어빵', '간식', 2000, 30),
 ('아이스크림', '간식', 2500, 30),
 ('마카롱', '간식', 3000, 20),
 ('브라우니', '간식', 3500, 15),
 ('떡라면', '식사', 5000, 15),
 ('라볶이', '식사', 6500, 12),
 ('돈가스', '식사', 8000, 10),
 ('치즈떡볶이', '식사', 7000, 10),
 ('볶음우동', '식사', 6500, 12),
 ('유부초밥', '식사', 4500, 15);
UPDATE menu SET sold_out = 1 WHERE menu_id = 5;  -- 츄러스(재고 0) 품절. Workbench 안전 모드(Safe Updates)는 키 없는 WHERE를 막으므로 번호로 지정
INSERT INTO game (name, genre, min_player, max_player, difficulty, play_min, stock, location) VALUES
 ('스플렌더', '전략', 2, 4, 2, 30, 1, 'A-2'),
 ('딕싯', '가족', 3, 6, 2, 30, 2, 'C-2'),
 ('우노', '카드', 2, 10, 1, 20, 4, 'B-2'),
 ('젠가', '파티', 2, 8, 1, 15, 3, 'C-1'),
 ('할리갈리', '카드', 2, 6, 1, 20, 2, 'B-1'),
 ('카탄', '전략', 3, 4, 3, 60, 2, 'A-1'),
 ('마피아', '추리', 5, 12, 2, 40, 1, 'D-1'),
 ('클루', '추리', 3, 6, 3, 50, 0, 'D-2'),
 ('텔레스트레이션', '파티', 4, 8, 1, 30, 1, 'E-1'),
 ('저스트 원', '파티', 3, 7, 1, 20, 2, 'E-2'),
 ('코드네임', '파티', 4, 8, 2, 20, 1, 'E-3'),
 ('스파이폴', '파티', 3, 8, 2, 15, 2, 'E-4'),
 ('위트 앤 웨이저', '파티', 4, 7, 1, 30, 1, 'E-5'),
 ('픽처스', '파티', 3, 5, 1, 30, 1, 'E-6'),
 ('쏘 클로버', '파티', 3, 6, 1, 30, 3, 'E-7'),
 ('타임즈 업', '파티', 4, 12, 1, 40, 1, 'E-8'),
 ('디크립토', '파티', 3, 8, 2, 45, 1, 'E-9'),
 ('도블 파티', '파티', 2, 8, 1, 15, 2, 'E-10'),
 ('루미큐브', '가족', 2, 4, 2, 40, 1, 'C-3'),
 ('티켓 투 라이드', '가족', 2, 5, 2, 60, 1, 'C-4'),
 ('카르카손', '가족', 2, 5, 2, 40, 2, 'C-5'),
 ('부루마블', '가족', 2, 4, 1, 60, 1, 'C-6'),
 ('킹도미노', '가족', 2, 4, 1, 20, 3, 'C-7'),
 ('아줄', '가족', 2, 4, 2, 40, 1, 'C-8'),
 ('라스베가스', '가족', 2, 5, 1, 30, 2, 'C-9'),
 ('블로커스', '가족', 2, 4, 1, 30, 2, 'C-10'),
 ('쿼클', '가족', 2, 4, 1, 45, 2, 'C-11'),
 ('우봉고', '가족', 1, 4, 1, 25, 3, 'C-12'),
 ('테라포밍 마스', '전략', 1, 5, 4, 120, 2, 'A-3'),
 ('윙스팬', '전략', 1, 5, 3, 60, 2, 'A-4'),
 ('아그리콜라', '전략', 1, 4, 4, 120, 1, 'A-5'),
 ('푸에르토리코', '전략', 3, 5, 4, 90, 3, 'A-6'),
 ('세븐 원더스', '전략', 3, 7, 3, 40, 1, 'A-7'),
 ('아크 노바', '전략', 1, 4, 5, 150, 1, 'A-8'),
 ('브라스', '전략', 2, 4, 5, 120, 1, 'A-9'),
 ('그레이트 웨스턴 트레일', '전략', 2, 4, 4, 120, 1, 'A-10'),
 ('듄 임페리움', '전략', 1, 4, 4, 90, 2, 'A-11'),
 ('다빈치 코드', '추리', 2, 4, 1, 15, 1, 'D-3'),
 ('레지스탕스 아발론', '추리', 5, 10, 2, 30, 3, 'D-4'),
 ('디셉션 홍콩 살인사건', '추리', 4, 12, 2, 30, 2, 'D-5'),
 ('미스테리움', '추리', 2, 7, 2, 45, 2, 'D-6'),
 ('셜록 홈즈 컨설팅 탐정', '추리', 1, 8, 3, 90, 1, 'D-7'),
 ('원나잇 얼티밋 웨어울프', '추리', 3, 10, 1, 10, 2, 'D-8'),
 ('언락!', '추리', 1, 6, 3, 60, 3, 'D-9'),
 ('탐정 클럽', '추리', 4, 8, 2, 45, 3, 'D-10'),
 ('스코틀랜드 야드', '추리', 3, 6, 2, 45, 2, 'D-11'),
 ('도블', '카드', 2, 8, 1, 15, 3, 'B-3'),
 ('6 님트!', '카드', 2, 10, 1, 30, 3, 'B-4'),
 ('더 마인드', '카드', 2, 4, 1, 20, 2, 'B-5'),
 ('스컬킹', '카드', 2, 8, 2, 45, 1, 'B-6'),
 ('러브레터', '카드', 2, 6, 1, 20, 2, 'B-7'),
 ('도미니언', '카드', 2, 4, 3, 30, 1, 'B-8'),
 ('코요테', '카드', 3, 10, 1, 20, 2, 'B-9'),
 ('보난자', '카드', 2, 7, 2, 45, 1, 'B-10'),
 ('슬리핑 퀸즈', '카드', 2, 5, 1, 20, 1, 'B-11');
INSERT INTO member (name, phone1, phone2, phone3, gender, join_date) VALUES
 ('김민수', '010', '1234', '5678', 'M', '2026-03-01'),
 ('이서연', '010', '2345', '1122', 'F', '2026-05-10'),
 ('박준호', '010', '8380', '7473', 'M', '2026-06-27'),
 ('최우진', '010', '4045', '9340', 'M', '2026-06-27'),
 ('정민혁', '010', '3044', '6796', 'M', '2026-05-03'),
 ('강태윤', '010', '3829', '7022', 'M', '2026-01-09'),
 ('조성민', '010', '2156', '9602', 'M', '2026-05-24'),
 ('윤재원', '010', '4484', '6801', 'M', '2026-07-05'),
 ('장도훈', '010', '4133', '5245', 'M', '2026-08-02'),
 ('임건', '010', '8671', '2318', 'M', '2026-04-24'),
 ('한승우', '010', '5366', '2736', 'M', '2026-06-18'),
 ('오지환', '010', '9321', '6422', 'M', '2026-05-26'),
 ('서준영', '010', '5933', '9459', 'M', '2026-07-19'),
 ('신동현', '010', '9780', '5585', 'M', '2026-07-15'),
 ('권혁', '010', '8671', '9849', 'M', '2026-10-13'),
 ('김하늘', '010', '5820', '8001', 'F', '2026-10-05'),
 ('이수아', '010', '2550', '1231', 'F', '2026-02-17'),
 ('박지민', '010', '2090', '6860', 'F', '2026-08-22'),
 ('최윤서', '010', '7598', '5592', 'F', '2026-09-04'),
 ('정다은', '010', '6347', '4043', 'F', '2026-09-14'),
 ('강서윤', '010', '5824', '6539', 'F', '2026-10-26'),
 ('조예진', '010', '7977', '7258', 'F', '2026-04-27'),
 ('윤채원', '010', '5046', '4062', 'F', '2026-03-04'),
 ('장민지', '010', '2986', '2615', 'F', '2026-09-19'),
 ('임소연', '010', '4612', '8439', 'F', '2026-10-13'),
 ('한유진', '010', '5967', '9169', 'F', '2026-09-18'),
 ('오세빈', '010', '3588', '9840', 'F', '2026-05-27'),
 ('서하린', '010', '3164', '6246', 'F', '2026-09-12'),
 ('신지아', '010', '4972', '6831', 'F', '2026-01-26'),
 ('권나경', '010', '2371', '7006', 'F', '2026-10-06');
