# ② 송하안: 회원·결제 (결제는 최신 10건)
USE dicepos;

SELECT * FROM member;
SELECT * FROM payment ORDER BY pay_id DESC LIMIT 10;
SELECT * FROM payment_detail ORDER BY pay_detail_id DESC LIMIT 10;
