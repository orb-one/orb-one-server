-- 기존 프론트엔드는 Asia/Seoul 날짜 경계를 오프셋 없는 시각으로 저장했다.
-- 해당 경계 패턴만 UTC 벽시각으로 옮기고, 시스템 생성 시각과 이미 UTC인 일정은 유지한다.
-- 기존 23:59:59 종료값은 다음 날 00:00 KST의 배타적 종료 경계로 정규화한다.
UPDATE practice
SET start_date = DATE_SUB(start_date, INTERVAL 9 HOUR),
    end_date = DATE_SUB(DATE_ADD(end_date, INTERVAL 1 SECOND), INTERVAL 9 HOUR),
    updated_at = updated_at
WHERE TIME(start_date) = '00:00:00'
  AND TIME(end_date) = '23:59:59'
  AND end_date >= start_date;
