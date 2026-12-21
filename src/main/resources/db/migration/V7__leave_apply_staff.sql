INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'leave.apply'
WHERE r.code IN (
    'TEACHER',
    'CLASS_TEACHER',
    'HOD',
    'SPORTS_TEACHER',
    'EXAM_COORDINATOR',
    'LIBRARIAN',
    'ACCOUNTANT',
    'FEE_OFFICER',
    'ADMISSION_OFFICER',
    'VICE_PRINCIPAL'
)
  AND NOT EXISTS (
      SELECT 1 FROM role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );
