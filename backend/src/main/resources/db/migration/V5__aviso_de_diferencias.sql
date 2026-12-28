-- Un comprobante entra al aviso recién cuando un ajuste atrasado cambia el honorario de su mes (RF-030).
UPDATE comprobante SET excluido_aviso_diferencias = 1;
