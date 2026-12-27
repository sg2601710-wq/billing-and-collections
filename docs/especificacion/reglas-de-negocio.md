# Reglas de negocio del Sistema de Facturación

## 1. Alcance y terminología

Este documento describe la operatoria acordada para gestionar servicios, emitir y enviar comprobantes, registrar cobros y consultar deudas. Los identificadores corresponden a la entrevista y conservan la última definición confirmada.

- **Empresa y establecimiento.** La empresa se identifica por su nombre y CUIT. Puede tener varios establecimientos con servicios, honorarios y contactos distintos.
- **Servicio y comprobante.** El servicio es la prestación acordada. La factura o el recibo documentan el importe a cobrar; un recibo mensual puede estar impago.
- **Período y fecha de emisión.** El período identifica el mes que se factura. La fecha que figura en el comprobante puede pertenecer a otro mes.
- **Pendiente de generar y pendiente de completar.** En el primer caso falta crear el comprobante del período. En el segundo ya se generó, pero faltan datos para completarlo.
- **Pendiente de pago y vencido.** El primero tiene saldo por cobrar. El segundo además alcanzó el vencimiento con saldo impago. Un anticipo disponible se muestra por separado hasta que lo apliques.

## 2. Reglas confirmadas

### 2.1. Empresas, establecimientos y servicios

<a id="rn-001"></a>

#### RN-001 — Empresa y establecimientos

Una empresa puede tener varios establecimientos con el mismo CUIT. NORTE y SUR cuentan como establecimientos de GRUPO ANDINO.

<a id="rn-004"></a>

#### RN-004 — Periodicidad de los servicios permanentes

Por cada servicio permanente corresponde emitir un comprobante mensual de cada tipo acordado: factura, recibo o ambos. La emisión es independiente del cobro.

<a id="rn-070"></a>

#### RN-070 — Clasificación por establecimiento

Los establecimientos del mismo CUIT pueden tener distintos tipos de facturación. NORTE puede ser «fija factura» y SUR «fija recibo».

<a id="rn-071"></a>

#### RN-071 — Tipos coexistentes en un establecimiento

Para distintos servicios permanentes del mismo establecimiento pueden emitirse factura y recibo en el mismo mes.

<a id="rn-072"></a>

#### RN-072 — Significado del tipo fijo

El tipo describe el comprobante que corresponde generar todos los meses por el servicio. «Fija recibo» supone un recibo mensual. Un mismo servicio puede llevar factura y recibo en el mismo mes, cada uno con su propio honorario.

<a id="rn-080"></a>

#### RN-080 — Primer período facturable

Se determina según lo acordado por servicio. Si comienza el 20 de abril y se pacta facturar desde mayo, abril no queda pendiente.

<a id="rn-081"></a>

#### RN-081 — Importe inicial de mes incompleto

Cuando corresponde facturar el mes en que comenzó el servicio, ingresás manualmente el importe de ese primer comprobante.

<a id="rn-082"></a>

#### RN-082 — Honorario posterior al primer mes

Desde el mes siguiente se cobra el honorario completo. Facturar $40.000 por el primer abril no altera los $100.000 mensuales acordados.

<a id="rn-083"></a>

#### RN-083 — Último mes facturable

Elegís manualmente el último período que corresponde facturar al terminar el servicio. Los meses posteriores dejan de generar pendientes.

<a id="rn-084"></a>

#### RN-084 — Importe del último mes

Se factura el honorario completo vigente para el último mes elegido, aunque el servicio termine antes de su último día.

<a id="rn-085"></a>

#### RN-085 — Suspensión antes de emitir

Si la suspensión cubre todo el mes y el comprobante todavía no fue emitido, desaparece de los pendientes de generación de ese servicio.

<a id="rn-086"></a>

#### RN-086 — Suspensión después de emitir

Una factura o un recibo ya emitido sigue vigente y debe cobrarse aunque después se conozca la suspensión del mes.

<a id="rn-087"></a>

#### RN-087 — Confirmación de reanudación

Para que un servicio suspendido vuelva a generar comprobantes, debés confirmar manualmente que se reanudó.

<a id="rn-088"></a>

#### RN-088 — Períodos después de la reanudación

Se recuperan los pendientes desde el mes efectivo de regreso. Si confirmás en octubre que se retomó en septiembre, aparecen ambos meses si siguen sin emitir.

<a id="rn-165"></a>

#### RN-165 — Inicio sin deuda histórica

La operatoria empieza en limpio. Solo se cargan facturas nuevas. Los comprobantes y las deudas anteriores quedan fuera del saldo inicial.

### 2.2. Facturas y recibos

<a id="rn-002"></a>

#### RN-002 — Facturación por establecimiento

Los servicios de distintos establecimientos se facturan por separado. Una misma empresa puede recibir varias facturas en el mes.

<a id="rn-003"></a>

#### RN-003 — Comprobante por servicio

Cada nuevo servicio da lugar a un comprobante separado, aun si se presta al mismo establecimiento en el mismo mes.

<a id="rn-005"></a>

#### RN-005 — Plazo ordinario del recibo mensual

El recibo mensual corresponde al mes del servicio y puede emitirse hasta su último día inclusive, aunque siga impago. Para la emisión posterior se aplica la RN-007.

<a id="rn-006"></a>

#### RN-006 — Plazo ordinario de la factura mensual

El plazo ordinario incluye el último día calendario del mes del servicio. Una factura de marzo emitida el 31 de marzo está en término.

<a id="rn-007"></a>

#### RN-007 — Plazo adicional para comprobantes fijos

Las facturas y los recibos fijos pendientes pueden emitirse dentro de los cuatro primeros días corridos del mes siguiente. El día 4 está incluido, incluso si es domingo.

<a id="rn-008"></a>

#### RN-008 — Emisión fuera del plazo adicional

Pasado el día 4 se admite emitir el comprobante pendiente conservando el período del servicio. Podés elegir la fecha de emisión manualmente, incluso conservar la fecha propuesta del mes anterior.

<a id="rn-009"></a>

#### RN-009 — Fecha propuesta durante el plazo adicional

Del día 1 al 4 se propone el último día calendario del período pendiente para facturas y recibos. Por ejemplo, el 3 de abril se propone el 31 de marzo aunque haya sido domingo.

<a id="rn-010"></a>

#### RN-010 — Servicio adicional de un establecimiento «fija factura»

El servicio puntual se factura por separado y puede emitirse el mismo día de la prestación. Un trabajo realizado el 12 de marzo puede facturarse ese día.

<a id="rn-011"></a>

#### RN-011 — Momento de facturación eventual

Quien factura decide cuándo confeccionar la factura eventual, sin plazo máximo desde la prestación. Un servicio de marzo puede facturarse en abril.

<a id="rn-012"></a>

#### RN-012 — Fecha de emisión eventual

La fecha consignada se elige manualmente. Para un servicio del 3 de marzo cuya factura se confecciona el 5 de abril se admite tanto el 1 de marzo como el 10 de abril.

<a id="rn-013"></a>

#### RN-013 — Comprobante de una empresa eventual

Para los servicios de una empresa eventual se emite factura. El servicio puntual adicional de un establecimiento «fija recibo» se rige por la RN-014.

<a id="rn-014"></a>

#### RN-014 — Comprobante adicional de «fija recibo»

Quien factura elige, según su criterio, factura o recibo para un servicio puntual adicional. El acuerdo mensual del servicio habitual se conserva.

<a id="rn-015"></a>

#### RN-015 — Emisión del adicional de «fija recibo»

El comprobante elegido para el adicional se emite cuando quien factura lo decide. Un servicio adicional de marzo puede documentarse en abril.

<a id="rn-073"></a>

#### RN-073 — Inicio de la generación mensual

La generación se inicia manualmente mediante «Generar facturas». Incluye tanto facturas como recibos fijos del período.

<a id="rn-074"></a>

#### RN-074 — Generación solo de faltantes

Por cada servicio, tipo y período solo se genera el comprobante faltante. Si el recibo de abril ya existe, otra generación de abril lo conserva. Si el servicio también lleva factura y falta la de abril, se genera solo la factura.

<a id="rn-075"></a>

#### RN-075 — Recordatorio de generación

En cada ingreso aparecen los comprobantes fijos pendientes de generar del mes en curso y de los anteriores. En mayo todavía se muestran los pendientes de abril.

<a id="rn-076"></a>

#### RN-076 — Generación por período elegido

Elegís por separado el mes a generar. Podés generar los comprobantes de abril sin generar los de mayo.

<a id="rn-077"></a>

#### RN-077 — Emisión durante el mes

Podés emitir facturas y recibos fijos cualquier día del mes del servicio. No es obligatorio esperar al último día.

<a id="rn-078"></a>

#### RN-078 — Fecha propuesta y edición manual

Para el mes en curso se propone el día actual. Para un período anterior se propone su último día calendario. En ambos casos podés elegir otra fecha.

<a id="rn-079"></a>

#### RN-079 — Indicación de plazo superado

Desde el día 5, el recordatorio de un comprobante fijo del mes anterior indica que pasó el plazo del día 4. Continúa disponible para generar.

<a id="rn-095"></a>

#### RN-095 — Número de factura de ARCA

Ingresás manualmente el número provisto por ARCA para cada factura. La generación mensual no lo asigna.

<a id="rn-096"></a>

#### RN-096 — Factura sin número de ARCA

Una factura generada sin su número de ARCA queda pendiente de completar hasta que lo cargues y reúna los datos requeridos.

<a id="rn-097"></a>

#### RN-097 — Recordatorio de comprobantes incompletos

Las facturas generadas sin completar aparecen en el ingreso separadas de las que faltan generar. Son dos tareas distintas.

<a id="rn-099"></a>

#### RN-099 — Datos para completar una factura

Se requieren número de ARCA, CUIT, nombre de la empresa y monto. El PDF es opcional.

<a id="rn-102"></a>

#### RN-102 — Datos para completar un recibo

Se requieren CUIT, nombre de la empresa, monto y número propio del recibo. El número de ARCA corresponde solo a facturas.

<a id="rn-103"></a>

#### RN-103 — Cierre del recibo completo

Al reunir los datos requeridos, el recibo queda completo sin otra confirmación. Si falta su número propio sigue pendiente.

<a id="rn-106"></a>

#### RN-106 — Generación mientras se espera la orden

Si falta la orden que esperás para emitir, podés generar el pendiente del servicio junto con los del mes. Su factura queda pendiente de completar al faltar el número de ARCA.

<a id="rn-107"></a>

#### RN-107 — Aviso mientras se espera emitir

Mientras esperás la orden y la factura sigue incompleta, corresponde el recordatorio de pendiente de completar. No corresponde un aviso de deuda vencida por ese pendiente.

<a id="rn-133"></a>

#### RN-133 — Número de ARCA duplicado

Se avisa y se bloquea la carga de un número de factura ya registrado. El dato usado en la operatoria es el número simple, por ejemplo 6261.

<a id="rn-134"></a>

#### RN-134 — Identificación de un recibo

Podés reconocer un recibo por el mes de emisión, el nombre de la empresa y su número propio.

<a id="rn-135"></a>

#### RN-135 — Asignación del número de recibo

Ingresás manualmente el número del recibo. Si aún no lo cargaste, el recibo queda pendiente de completar.

<a id="rn-136"></a>

#### RN-136 — Número de recibo duplicado

Se avisa y se bloquea otro recibo con el mismo número aunque corresponda a una empresa distinta.

<a id="rn-137"></a>

#### RN-137 — Numeraciones independientes

Una factura y un recibo pueden tener el mismo número. La factura 125 y el recibo 125 pueden coexistir.

### 2.3. Descripciones, órdenes de compra e importes

<a id="rn-049"></a>

#### RN-049 — Precisión del honorario facturado

En el cálculo del comprobante se utiliza el honorario exacto, sin redondearlo. Para la deuda de una factura cuyo total difiere del emitido por ARCA rige la RN-179.

<a id="rn-104"></a>

#### RN-104 — Período en la descripción

La descripción indica el mes que elegiste facturar. Si generás abril en mayo y ponés fecha de emisión de mayo, sigue diciendo «período abril».

<a id="rn-105"></a>

#### RN-105 — Recepción de la orden cuando se exige

Si se requiere nueva orden por un aumento, esperás a recibirla antes de emitir. En esa operatoria, disponer del número de ARCA implica que ya recibiste la orden.

<a id="rn-108"></a>

#### RN-108 — Número de orden en la descripción

Podés registrar el número de orden para incluirlo en la descripción. Es independiente del número de factura que asigna ARCA.

<a id="rn-109"></a>

#### RN-109 — Reutilización de la orden vigente

Cargás la orden una vez para el servicio y se reutiliza en los comprobantes mensuales hasta el ajuste correspondiente.

<a id="rn-110"></a>

#### RN-110 — Orden del período facturado

Se usa la orden vigente para el mes elegido. Si OC-100 corresponde a abril y OC-200 a mayo, generar abril en mayo sigue tomando OC-100.

<a id="rn-111"></a>

#### RN-111 — Comprobantes que usan orden de compra

Los recibos no requieren orden. En facturas, su uso depende de lo acordado con el cliente para el servicio.

<a id="rn-112"></a>

#### RN-112 — Diferencias entre establecimientos para las órdenes

Un mismo CUIT puede tener establecimientos con acuerdos distintos respecto de la orden. Exigirla para NORTE no implica exigirla para SUR.

<a id="rn-113"></a>

#### RN-113 — Carga opcional de la orden

Para cualquier servicio es opcional registrar el número de orden. Podés editar la descripción. Dejar vacío ese dato no impide completar una factura que reúne los requisitos de la RN-099.

<a id="rn-114"></a>

#### RN-114 — Edición individual de una descripción

Una edición puntual afecta solo al comprobante editado. Una aclaración de abril no pasa a mayo.

<a id="rn-115"></a>

#### RN-115 — Cambio de descripción habitual

La descripción de cada comprobante mensual se arma con el nombre del servicio, el período facturado y, en las facturas, la orden de compra vigente si la hay. Podés cargar una descripción habitual, que reemplaza al nombre del servicio desde el período correspondiente. El período y la orden se agregan igual.

<a id="rn-116"></a>

#### RN-116 — Descripción histórica del período

Un comprobante pendiente de un período anterior conserva la descripción aplicable entonces. Un cambio desde mayo no altera la descripción para abril.

<a id="rn-155"></a>

#### RN-155 — Neto de una factura eventual

El monto que ingresás por el servicio es neto. Para obtener el total a cobrar se calcula automáticamente el IVA.

<a id="rn-156"></a>

#### RN-156 — IVA de las facturas

En los servicios eventuales y en «fija factura» se suma el 21 % al neto. $100.000 netos dan $21.000 de IVA y $121.000 de total.

<a id="rn-157"></a>

#### RN-157 — Importe de los recibos

Un recibo no lleva IVA. El monto cargado es el total absoluto a cobrar: $100.000 cargados son $100.000 de recibo.

<a id="rn-179"></a>

#### RN-179 — Total definitivo según ARCA

Cuando el cálculo propio difiere del comprobante emitido, la deuda toma el importe de ARCA. Si el cálculo da $121.001,21 y ARCA indica $121.001,20, la deuda inicial es $121.001,20. La tolerancia por centavos se usa al pagar.

### 2.4. Honorarios y aumentos

<a id="rn-034"></a>

#### RN-034 — Actualización del honorario

Al llegar la fecha prevista, actualizás manualmente el honorario. El solo transcurso del plazo no fija un importe nuevo.

<a id="rn-035"></a>

#### RN-035 — Vigencia del ajuste previsto

El importe actualizado rige desde la fecha prevista para el ajuste. Si lo cargás el 10 de abril con ajuste previsto para el 1, rige desde el 1 de abril.

<a id="rn-036"></a>

#### RN-036 — Aviso de diferencia por ajuste tardío

Al cargar un ajuste se informa la diferencia con comprobantes ya emitidos alcanzados por él, según su estado de pago. Alcanza con el aviso. Decidís manualmente qué hacer con la diferencia.

<a id="rn-037"></a>

#### RN-037 — Ajuste independiente por establecimiento

Un aumento acordado para NORTE puede aplicarse sin cambiar el honorario de SUR, aunque compartan CUIT.

<a id="rn-038"></a>

#### RN-038 — Ajuste independiente por servicio

Dentro de un mismo establecimiento podés actualizar un servicio sin modificar los honorarios de los demás. Si un servicio lleva factura y recibo, cada uno se actualiza por separado.

<a id="rn-039"></a>

#### RN-039 — Vigencia de un ajuste fuera de fecha

Cuando acordás un aumento fuera de la fecha prevista, elegís manualmente desde cuándo rige.

<a id="rn-040"></a>

#### RN-040 — Aumento dentro del mes

Para servicios mensuales se factura el mes completo al nuevo valor, sin prorrateo. Un aumento vigente desde el 15 de abril se aplica al comprobante de abril completo.

<a id="rn-041"></a>

#### RN-041 — Honorario del período facturado

El mes del servicio determina el honorario. Una factura de marzo emitida en abril conserva el honorario de marzo.

<a id="rn-042"></a>

#### RN-042 — Segunda carga del mismo ajuste

Otra carga para el mismo servicio, tipo de comprobante y mes corrige y reemplaza la anterior. No se acumulan dos aumentos para ese período.

<a id="rn-043"></a>

#### RN-043 — Corrección de ajuste sin aviso

La corrección de un ajuste ya cargado no requiere el aviso de diferencia de la RN-036, aunque ya se haya emitido un comprobante al valor anterior.

<a id="rn-044"></a>

#### RN-044 — Consulta ante ajuste pendiente

Al facturar un servicio cuyo ajuste ya corresponde, se consulta si querés mantener el honorario vigente o ingresar otro. Alcanza con preguntar al facturar, sin aviso al ingresar.

<a id="rn-045"></a>

#### RN-045 — Continuidad del ajuste pendiente

Si mantenés el valor actual, emitís por ese valor y el ajuste sigue pendiente. Si al mes siguiente continúa sin cargarse, se vuelve a preguntar.

<a id="rn-046"></a>

#### RN-046 — Próxima fecha de ajuste

Elegís manualmente la próxima fecha, incluso cuando el servicio tiene una frecuencia acordada, por ejemplo trimestral.

<a id="rn-047"></a>

#### RN-047 — Aumento porcentual o importe manual

Podés ingresar un porcentaje para calcular el honorario o cargar directamente el nuevo honorario completo. Si pasa de $100.000 a $115.000, en la modalidad manual ingresás $115.000.

<a id="rn-048"></a>

#### RN-048 — Precisión del cálculo porcentual

Se conserva el resultado exacto. Un aumento del 7,5 % sobre $100.001 deja un honorario de $107.501,075.

<a id="rn-144"></a>

#### RN-144 — Historial y fecha de registro del honorario

Se distingue vigencia de fecha de registro. Se propone el día de carga y podés editarlo. Si corregís, queda solo el importe corregido con su fecha de registro. Por defecto, el día de la corrección.

<a id="rn-145"></a>

#### RN-145 — Decisión por servicio al generar

Si hay varios ajustes pendientes, decidís separadamente para cada servicio si mantener o cambiar su importe. Mantener el de NORTE no impide actualizar el de SUR.

<a id="rn-146"></a>

#### RN-146 — Base al corregir un porcentaje

Se toma el honorario anterior al ajuste corregido. Reemplazar el 10 % por el 15 % sobre $100.000 da $115.000.

<a id="rn-147"></a>

#### RN-147 — Base de un nuevo aumento

Un aumento posterior se calcula sobre el honorario vigente. Un nuevo 10 % sobre $115.000 da $126.500.

<a id="rn-159"></a>

#### RN-159 — Diferencias netas y con IVA

Para facturas alcanzadas por el aviso retroactivo se muestran ambos importes. Un aumento de $20.000 netos representa $24.200 con IVA.

<a id="rn-160"></a>

#### RN-160 — Detalle y suma de diferencias

Si hay varias facturas afectadas, se informan las diferencias netas y con IVA por factura y en total.

<a id="rn-161"></a>

#### RN-161 — Exclusión de facturas pagadas del aviso

Una factura totalmente pagada queda fuera del detalle y de los totales de diferencias por ajuste retroactivo.

<a id="rn-162"></a>

#### RN-162 — Factura parcialmente pagada en el aviso

Una factura parcialmente pagada se incluye por la diferencia completa del ajuste. El pago parcial no reduce la diferencia informada.

<a id="rn-163"></a>

#### RN-163 — Recibos en el aviso de ajuste

Se incluyen recibos impagos y parcialmente pagados con la diferencia completa sin IVA. Se excluyen los ya pagados.

<a id="rn-164"></a>

#### RN-164 — Subtotales y total del aviso

Se muestran subtotales por tipo de comprobante y un total general. $24.200 de diferencia en facturas con IVA y $20.000 en recibos suman $44.200.

### 2.5. Cobros y aplicación de pagos

<a id="rn-016"></a>

#### RN-016 — Estado después de un pago parcial

La factura permanece pendiente de pago si el cobro cubre solo parte del total y el saldo supera la tolerancia. Un pago de $60.000 sobre $100.000 deja la factura pendiente.

<a id="rn-018"></a>

#### RN-018 — Cancelación al completar el pago

Guardar el pago que cubre el saldo deja la factura pagada automáticamente. No se necesita una segunda confirmación.

<a id="rn-020"></a>

#### RN-020 — Una transferencia para varias facturas

La misma transferencia puede cancelar varias facturas. Un cobro de $150.000 puede cubrir una de $100.000 y otra de $50.000.

<a id="rn-021"></a>

#### RN-021 — Prioridad por fecha de emisión

Dentro del establecimiento identificado, si no se especifica factura, se acredita primero a la de emisión más antigua y el resto a la siguiente. De $120.000, pueden corresponder $100.000 a la primera y $20.000 a la segunda.

<a id="rn-022"></a>

#### RN-022 — Empate en antigüedad

Si las facturas tienen igual fecha de emisión y el cobro no alcanza para todas, elegís manualmente cuál acreditar cuando la empresa no indicó un destino.

<a id="rn-023"></a>

#### RN-023 — Destino indicado por la empresa

La indicación expresa del cliente tiene prioridad sobre la antigüedad. Puede pagarse la factura más reciente dejando pendiente una anterior.

<a id="rn-024"></a>

#### RN-024 — Cobro sin establecimiento identificado

Si hay deudas en varios establecimientos y el pago no identifica establecimiento ni factura, decidís manualmente dónde acreditarlo.

<a id="rn-025"></a>

#### RN-025 — Excedente como anticipo

El importe que supera la deuda queda disponible para una próxima factura, con la tolerancia de la RN-050. Un pago de $120.000 por una deuda de $100.000 deja $20.000 a favor.

<a id="rn-026"></a>

#### RN-026 — Uso del anticipo entre establecimientos

Decidís manualmente si reservás el anticipo para el establecimiento de origen o lo usás en otro de la misma empresa. Un saldo de NORTE puede aplicarse a SUR.

<a id="rn-027"></a>

#### RN-027 — Remanente del anticipo

El saldo que sobra después de aplicar un anticipo se conserva para un pago posterior. De $20.000 aplicados a una factura de $15.000 quedan $5.000 a favor.

<a id="rn-050"></a>

#### RN-050 — Tolerancia de excedentes

Una diferencia a favor menor que $1 se descarta. Desde $1 inclusive queda como anticipo. Sobre $100.000, pagar $100.000,99 no deja saldo a favor.

<a id="rn-051"></a>

#### RN-051 — Tolerancia de faltantes

Si falta menos de $1, la factura queda pagada. Si falta exactamente $1, queda pendiente por ese peso.

<a id="rn-052"></a>

#### RN-052 — Retenciones como pago

La retención informada por la empresa cuenta para cancelar la deuda sin requerir comprobante. $97.000 transferidos más $3.000 de retención cancelan $100.000.

<a id="rn-053"></a>

#### RN-053 — Consulta de pagos con retenciones

En la consulta posterior alcanza con ver el total aplicado. No se requiere separar el importe transferido del retenido.

<a id="rn-054"></a>

#### RN-054 — Datos de la transferencia

Se registran número, fecha, importe, banco y tipo de cuenta de destino. Por ejemplo, «Banco Macro, caja de ahorro» identifica el destino con el detalle requerido.

<a id="rn-055"></a>

#### RN-055 — Posible transferencia duplicada

Si coinciden número, fecha, importe, banco y tipo de cuenta de destino, se avisa antes de guardar. Decidís manualmente si son cobros distintos.

<a id="rn-056"></a>

#### RN-056 — Registro único de la transferencia

Una transferencia se registra una sola vez, indicando cuánto se acredita a cada factura. Distribuirla no crea otro cobro.

<a id="rn-061"></a>

#### RN-061 — Medios de pago

Transferencia y cheque son los medios habituales. También se admite efectivo ocasionalmente.

<a id="rn-062"></a>

#### RN-062 — Pago en efectivo

Indicás que el pago fue en efectivo y el importe. Se acredita directamente al comprobante sin otra carga adicional.

<a id="rn-063"></a>

#### RN-063 — Pago parcial de recibos

Los recibos admiten pagos parciales. Un recibo mensual de $100.000 con $60.000 acreditados queda pendiente por $40.000.

<a id="rn-148"></a>

#### RN-148 — Anticipo anterior a la primera factura

Podés registrar un cobro anticipado aunque no exista todavía una factura a la que aplicarlo.

<a id="rn-149"></a>

#### RN-149 — Aplicación manual de anticipos

Decidís si usar un anticipo al emitir una factura. Una factura de $80.000 mantiene esa deuda aunque haya $50.000 a favor todavía sin aplicar.

<a id="rn-150"></a>

#### RN-150 — Aplicación parcial de anticipos

Elegís cuánto usar. Aplicar $20.000 de un anticipo de $50.000 a una factura de $80.000 deja $60.000 pendientes y $30.000 disponibles.

<a id="rn-153"></a>

#### RN-153 — Fecha de aplicación del anticipo

En el historial de la factura, un pago parcial con anticipo lleva la fecha en que se aplicó. Si se recibió el 1 de abril y se aplicó el 15, figura el 15.

<a id="rn-154"></a>

#### RN-154 — Fecha de retención informada después

Si la retención se informa después de la transferencia, decidís manualmente qué fecha registrar para ella.

### 2.6. Cheques y bancos

<a id="rn-028"></a>

#### RN-028 — Cancelación mediante cheque

Al registrar la recepción de un cheque que cubre el saldo, la factura queda pagada. Una fecha de cobro futura no demora ese cambio.

<a id="rn-029"></a>

#### RN-029 — Rechazo y restitución de deuda

Al rechazarse un cheque ajustás manualmente cada factura afectada por el importe cubierto por ese cheque. Si se pagaron $60.000 por transferencia y $40.000 con el cheque, vuelven a adeudarse solo $40.000.

<a id="rn-030"></a>

#### RN-030 — Cheque de terceros

Se acepta un cheque emitido por otra empresa. El pago se acredita a la factura de la empresa que entrega el cheque.

<a id="rn-031"></a>

#### RN-031 — Entrega de un cheque recibido

Al entregar el cheque registrás a quién se lo diste y por qué motivo. Esto permite conocer el destino del cheque.

<a id="rn-032"></a>

#### RN-032 — Depósito en cuenta propia

Al depositar el cheque registrás el banco de destino y el tipo de cuenta. Son los datos del depósito, además de los del cheque.

<a id="rn-033"></a>

#### RN-033 — Aviso por cheque en poder de la empresa

Cumplidos 20 días corridos desde la fecha de cobro, se avisa en cada ingreso mientras el cheque siga en tu poder, sin depositar ni entregar. Para fecha de cobro 1 de marzo, el aviso comienza el 21 de marzo.

<a id="rn-057"></a>

#### RN-057 — Registro y distribución del cheque

El cheque se registra una sola vez y se puede distribuir entre varias facturas. Un cheque de $150.000 puede cubrir $100.000 en una y $50.000 en otra.

<a id="rn-058"></a>

#### RN-058 — Anticipo originado por cheque rechazado

La parte aún disponible deja de existir. Si ya aplicaste parte a otra factura, ajustás manualmente esa factura por el importe aplicado.

<a id="rn-059"></a>

#### RN-059 — Identificación del cheque

Se registran número, banco emisor, importe, fecha de pago, empresa que paga y facturas cubiertas. Para un cheque de terceros se identifican tanto el CUIT de quien paga como el de quien emitió el cheque.

<a id="rn-060"></a>

#### RN-060 — Fecha de pago con cheque

En la factura figura como fecha de pago la fecha de cobro consignada en el cheque. Si registrás el pago el 2 de abril con fecha de cobro el 10, figura el 10. No hace falta guardar la fecha real de recepción por separado.

<a id="rn-166"></a>

#### RN-166 — Aviso tras devolución bancaria

Si un cheque rechazado vuelve a tu poder, el aviso se reactiva con su fecha de cobro original. Si ya pasaron 20 días, aparece en el próximo ingreso.

<a id="rn-167"></a>

#### RN-167 — Devolución del cheque rechazado

Al devolver el cheque registrás destinatario y motivo. Cesa el aviso y se espera que la empresa entregue otro cheque.

<a id="rn-168"></a>

#### RN-168 — Saldo hasta el reemplazo

Si el importe sigue sin pagar, la factura permanece pendiente durante el tiempo entre devolución y reemplazo.

<a id="rn-169"></a>

#### RN-169 — Registro del reemplazo

Se acredita el cheque de reemplazo como pago nuevo. No es necesario enlazarlo con el cheque rechazado.

### 2.7. Deuda, vencimientos y consultas históricas

<a id="rn-017"></a>

#### RN-017 — Deuda sin intereses

El importe adeudado es el total menos los pagos aplicados, sujeto a la tolerancia por centavos. En el ejemplo anterior quedan $40.000, sin recargos por intereses.

<a id="rn-019"></a>

#### RN-019 — Factura pagada en la consulta

Cuando los pagos cubren el total, la factura figura pagada también en la consulta de deuda. Dos pagos de $60.000 y $40.000 sobre $100.000 dejan saldo cero.

<a id="rn-064"></a>

#### RN-064 — Plazo de vencimiento

El saldo impago vence a los 30 días corridos. El inicio depende del comprobante según RN-100 y RN-101. Un pago parcial posterior conserva el vencimiento original.

<a id="rn-065"></a>

#### RN-065 — Aviso de deuda vencida

En cada ingreso se avisa el saldo vencido y cuántos días lleva vencido. Si una corrección restituye saldo vencido, el aviso reaparece en el próximo ingreso con el atraso contado desde el vencimiento original.

<a id="rn-066"></a>

#### RN-066 — Consulta por establecimiento

La consulta de la empresa muestra los saldos de cada establecimiento por separado. NORTE puede tener deuda vencida mientras SUR solo tiene saldo aún no vencido.

<a id="rn-067"></a>

#### RN-067 — Detalle y total del establecimiento

Se muestran las facturas pagadas, el saldo pendiente de cada factura y el total adeudado. Dos saldos de $40.000 y $20.000 dan $60.000 en el establecimiento.

<a id="rn-068"></a>

#### RN-068 — Historial de pagos aplicados

Se ven todos los pagos aplicados al comprobante, también los parciales. Dos pagos de $30.000 y $20.000 deben poder consultarse individualmente.

<a id="rn-098"></a>

#### RN-098 — Incorporación de la factura a la deuda

La factura suma deuda al quedar completa. Una factura pendiente de completar por $100.000 todavía no incorpora esos $100.000 al saldo.

<a id="rn-100"></a>

#### RN-100 — Inicio del plazo para facturas

Los 30 días se cuentan desde la carga del número de ARCA. Para una factura fechada el 31 de marzo con número cargado el 5 de abril, el vencimiento es el 5 de mayo.

<a id="rn-101"></a>

#### RN-101 — Inicio del plazo para recibos

Los 30 días comienzan el día en que completás el recibo. Su fecha de emisión puede ser anterior.

<a id="rn-138"></a>

#### RN-138 — Consulta de deuda pagada

Al consultar una deuda cancelada ves que está pagada y la fecha de pago.

<a id="rn-139"></a>

#### RN-139 — Saldo a una fecha pasada

Podés consultar cuánto se debía al cierre de un día anterior. Una factura pendiente al 31 de marzo puede figurar pagada en la consulta actual.

<a id="rn-140"></a>

#### RN-140 — Efecto histórico de un cheque

El pago afecta el saldo desde que lo registrás. Si se registra el 2 de abril, el saldo al 31 de marzo sigue pendiente aunque el cheque se haya recibido antes en la realidad.

<a id="rn-141"></a>

#### RN-141 — Fecha del pago que cancela

Con varios pagos, se muestra la fecha del pago que completa el saldo, respetando la fecha definida para cada medio. Con efectivo el 2 de abril y una transferencia final el 8, figura el 8.

<a id="rn-151"></a>

#### RN-151 — Anticipo visible por separado

La consulta muestra el saldo pendiente y el anticipo disponible como importes separados hasta que lo apliques.

<a id="rn-152"></a>

#### RN-152 — Anticipo en el aviso de vencimiento

El aviso también distingue ambos importes. Muestra $80.000 vencidos y $50.000 disponibles si el anticipo aún no se aplicó.

<a id="rn-158"></a>

#### RN-158 — Deuda conjunta de facturas y recibos

El total adeudado suma sus saldos, tomando las facturas con IVA incluido. Una factura impaga de $121.000 y un recibo impago de $100.000 suman $221.000.

<a id="rn-177"></a>

#### RN-177 — Fecha histórica de la transferencia

Reduce la deuda desde el día en que la registrás. Si está fechada el 28 de marzo pero la cargás el 2 de abril, al consultar el 31 de marzo la deuda sigue pendiente.

<a id="rn-178"></a>

#### RN-178 — Corrección histórica de una acreditación

Una reasignación corrige el destino desde la fecha de registro original. Si el 2 de abril pasás a SUR un cobro del 28 de marzo acreditado a NORTE, en la consulta del 31 de marzo figura en SUR.

### 2.8. Correcciones y cancelaciones

<a id="rn-069"></a>

#### RN-069 — Reasignación de una acreditación

Quitás manualmente la aplicación errónea y trasladás el mismo cobro a la factura correcta. En el historial de la primera solo figuran los pagos que siguen aplicados.

<a id="rn-089"></a>

#### RN-089 — Corrección de una factura emitida

Podés editar manualmente el importe de una factura emitida sin pagos y conservar su número. La factura 6252 puede pasar de $120.000 a $100.000.

<a id="rn-090"></a>

#### RN-090 — Corrección con pagos parciales

Cambiar el total conserva los pagos aplicados. Un total corregido a $100.000 con $60.000 acreditados deja $40.000 pendientes.

<a id="rn-091"></a>

#### RN-091 — Excedente por corrección del total

Si el total corregido queda por debajo de lo pagado, podés guardar el excedente para una próxima factura. Con $110.000 pagados y total final de $100.000 quedan $10.000 a favor.

<a id="rn-092"></a>

#### RN-092 — Reapertura por aumento del total

Si corregís al alza una factura pagada y queda deuda, vuelve automáticamente a pendiente por la diferencia, con la tolerancia de la RN-051.

<a id="rn-093"></a>

#### RN-093 — Eliminación de factura duplicada

Podés eliminar manualmente la duplicada sin pagos. Si solo una recibió acreditaciones, conservás esa y eliminás la otra.

<a id="rn-094"></a>

#### RN-094 — Corrección manual de importes acreditados

Podés modificar el importe acreditado a una factura. Si ambas duplicadas recibieron pagos, decidís manualmente cómo corregir la distribución.

<a id="rn-170"></a>

#### RN-170 — Cancelación de transferencia

Si el banco revierte una transferencia, podés marcarla manualmente como cancelada.

<a id="rn-171"></a>

#### RN-171 — Restitución de las aplicaciones de la transferencia

Al cancelar una transferencia vuelven a quedar pendientes los importes que cubría en cada factura. Si cubría $100.000 en una y $50.000 en otra, ambos saldos se restituyen.

<a id="rn-172"></a>

#### RN-172 — Anticipo sin usar de transferencia cancelada

El excedente de la transferencia cancelada deja de estar disponible. Si había $20.000 de anticipo sin usar, se retiran esos $20.000.

<a id="rn-173"></a>

#### RN-173 — Anticipo aplicado de transferencia cancelada

Se restituyen los saldos de las facturas a las que se aplicó el anticipo y se retira el remanente disponible. De $20.000, si ya se usaron $8.000, vuelven a adeudarse $8.000 y se retiran los $12.000 restantes.

### 2.9. PDF y correo electrónico

<a id="rn-117"></a>

#### RN-117 — PDF de la factura

Podés asociar el PDF de ARCA a la factura para consultarlo más adelante.

<a id="rn-118"></a>

#### RN-118 — PDF opcional para completar

La factura completa suma deuda aunque todavía no adjuntes el PDF. El archivo es necesario para enviarlo desde el sistema.

<a id="rn-119"></a>

#### RN-119 — Contacto del establecimiento

El envío usa los contactos del establecimiento facturado. NORTE y SUR pueden tener contactos diferentes.

<a id="rn-120"></a>

#### RN-120 — Varias direcciones por establecimiento

Podés asociar más de un correo a cada establecimiento sin distinguir áreas, como Compras o Administración.

<a id="rn-121"></a>

#### RN-121 — Selección de destinatarios

Por defecto se seleccionan todos los correos del establecimiento. Para un envío particular podés elegir un solo destinatario.

<a id="rn-122"></a>

#### RN-122 — Envío de factura sin PDF

Se avisa que falta adjuntar el PDF y se impide el envío. La factura conserva su estado de completitud y su saldo.

<a id="rn-123"></a>

#### RN-123 — Envío manual del PDF

Una vez adjuntado el archivo, iniciás el envío mediante «Enviar PDF». Adjuntar el archivo no lo envía automáticamente.

<a id="rn-124"></a>

#### RN-124 — Consulta del envío

Al consultar la factura podés ver si ya se envió por correo.

<a id="rn-125"></a>

#### RN-125 — Envío parcial

Si falla el envío a alguno de los destinatarios elegidos, queda pendiente de envío. Se informa que no se pudo enviar a todos y se indican las direcciones fallidas.

<a id="rn-126"></a>

#### RN-126 — Reintento selectivo

Al reintentar se seleccionan por defecto solo las direcciones que fallaron. Podés cambiar la selección e incluir otros destinatarios.

<a id="rn-127"></a>

#### RN-127 — Pendiente original sin resolver

Enviar con éxito a otro destinatario no cierra el envío fallido a una dirección original. Mientras quede por atender, la factura sigue pendiente de envío.

<a id="rn-128"></a>

#### RN-128 — Corrección de direcciones

Podés modificar los correos asociados al establecimiento cuando una dirección sea incorrecta.

<a id="rn-129"></a>

#### RN-129 — Reintento a dirección corregida

Se usa el correo corregido en el reintento. Si tiene éxito y era el único pendiente, la factura queda enviada.

<a id="rn-130"></a>

#### RN-130 — Copia adicional de una factura enviada

Si el cliente solicita otra copia después de un envío completado, la reenviás por fuera del sistema.

<a id="rn-131"></a>

#### RN-131 — Confirmación de respuesta recibida

Marcás manualmente que recibiste la respuesta del cliente con el comprobante de pago. Es una constancia del correo recibido y no acredita dinero.

<a id="rn-132"></a>

#### RN-132 — Respuesta referida a varias facturas

Si un correo cubre dos facturas, marcás manualmente la recepción en cada factura que corresponda.

<a id="rn-142"></a>

#### RN-142 — Establecimiento sin correo

Si no hay correo asociado, se informa al intentar enviar. Si lo necesitás, hacés el envío por fuera del sistema.

<a id="rn-143"></a>

#### RN-143 — Marca manual de envío externo

Podés marcar manualmente como enviada por correo una factura que enviaste por fuera del sistema.

<a id="rn-174"></a>

#### RN-174 — PDF opcional del recibo

El recibo admite PDF para enviarlo al cliente. Con CUIT, nombre, monto y número propio ya queda completo y suma deuda aunque el archivo se adjunte después.

<a id="rn-175"></a>

#### RN-175 — Envío de recibo sin PDF

Se avisa que falta el archivo y se bloquea el envío. El recibo conserva su estado completo y su saldo.

<a id="rn-176"></a>

#### RN-176 — Correo de recibos

El envío de recibos sigue las mismas reglas de correo que el de facturas, incluida la selección de destinatarios del establecimiento, el registro del estado y los reintentos.

## 3. Decisiones pendientes de validación

No quedaron decisiones abiertas de las cinco identificadas al revisar el borrador. Sus resoluciones son:

| Tema consultado | Resolución confirmada |
|---|---|
| PDF y correo de recibos | El archivo es opcional para completar y obligatorio para enviar. Se aplican las reglas de envío de facturas (RN-174 a RN-176). |
| Servicio puntual adicional de «fija factura» | Puede emitirse el mismo día de la prestación (RN-010). |
| Transferencia registrada después de su fecha | Para la consulta histórica cuenta desde el registro (RN-177). |
| Acreditación reasignada después del cierre | La consulta histórica muestra el destino corregido desde el registro original (RN-178). |
| Diferencia con el total de ARCA | La deuda toma el total emitido por ARCA (RN-179). |

## 4. Índice por identificador

- [RN-001 — Empresa y establecimientos](#rn-001)
- [RN-002 — Facturación por establecimiento](#rn-002)
- [RN-003 — Comprobante por servicio](#rn-003)
- [RN-004 — Periodicidad de los servicios permanentes](#rn-004)
- [RN-005 — Plazo ordinario del recibo mensual](#rn-005)
- [RN-006 — Plazo ordinario de la factura mensual](#rn-006)
- [RN-007 — Plazo adicional para comprobantes fijos](#rn-007)
- [RN-008 — Emisión fuera del plazo adicional](#rn-008)
- [RN-009 — Fecha propuesta durante el plazo adicional](#rn-009)
- [RN-010 — Servicio adicional de un establecimiento «fija factura»](#rn-010)
- [RN-011 — Momento de facturación eventual](#rn-011)
- [RN-012 — Fecha de emisión eventual](#rn-012)
- [RN-013 — Comprobante de una empresa eventual](#rn-013)
- [RN-014 — Comprobante adicional de «fija recibo»](#rn-014)
- [RN-015 — Emisión del adicional de «fija recibo»](#rn-015)
- [RN-016 — Estado después de un pago parcial](#rn-016)
- [RN-017 — Deuda sin intereses](#rn-017)
- [RN-018 — Cancelación al completar el pago](#rn-018)
- [RN-019 — Factura pagada en la consulta](#rn-019)
- [RN-020 — Una transferencia para varias facturas](#rn-020)
- [RN-021 — Prioridad por fecha de emisión](#rn-021)
- [RN-022 — Empate en antigüedad](#rn-022)
- [RN-023 — Destino indicado por la empresa](#rn-023)
- [RN-024 — Cobro sin establecimiento identificado](#rn-024)
- [RN-025 — Excedente como anticipo](#rn-025)
- [RN-026 — Uso del anticipo entre establecimientos](#rn-026)
- [RN-027 — Remanente del anticipo](#rn-027)
- [RN-028 — Cancelación mediante cheque](#rn-028)
- [RN-029 — Rechazo y restitución de deuda](#rn-029)
- [RN-030 — Cheque de terceros](#rn-030)
- [RN-031 — Entrega de un cheque recibido](#rn-031)
- [RN-032 — Depósito en cuenta propia](#rn-032)
- [RN-033 — Aviso por cheque en poder de la empresa](#rn-033)
- [RN-034 — Actualización del honorario](#rn-034)
- [RN-035 — Vigencia del ajuste previsto](#rn-035)
- [RN-036 — Aviso de diferencia por ajuste tardío](#rn-036)
- [RN-037 — Ajuste independiente por establecimiento](#rn-037)
- [RN-038 — Ajuste independiente por servicio](#rn-038)
- [RN-039 — Vigencia de un ajuste fuera de fecha](#rn-039)
- [RN-040 — Aumento dentro del mes](#rn-040)
- [RN-041 — Honorario del período facturado](#rn-041)
- [RN-042 — Segunda carga del mismo ajuste](#rn-042)
- [RN-043 — Corrección de ajuste sin aviso](#rn-043)
- [RN-044 — Consulta ante ajuste pendiente](#rn-044)
- [RN-045 — Continuidad del ajuste pendiente](#rn-045)
- [RN-046 — Próxima fecha de ajuste](#rn-046)
- [RN-047 — Aumento porcentual o importe manual](#rn-047)
- [RN-048 — Precisión del cálculo porcentual](#rn-048)
- [RN-049 — Precisión del honorario facturado](#rn-049)
- [RN-050 — Tolerancia de excedentes](#rn-050)
- [RN-051 — Tolerancia de faltantes](#rn-051)
- [RN-052 — Retenciones como pago](#rn-052)
- [RN-053 — Consulta de pagos con retenciones](#rn-053)
- [RN-054 — Datos de la transferencia](#rn-054)
- [RN-055 — Posible transferencia duplicada](#rn-055)
- [RN-056 — Registro único de la transferencia](#rn-056)
- [RN-057 — Registro y distribución del cheque](#rn-057)
- [RN-058 — Anticipo originado por cheque rechazado](#rn-058)
- [RN-059 — Identificación del cheque](#rn-059)
- [RN-060 — Fecha de pago con cheque](#rn-060)
- [RN-061 — Medios de pago](#rn-061)
- [RN-062 — Pago en efectivo](#rn-062)
- [RN-063 — Pago parcial de recibos](#rn-063)
- [RN-064 — Plazo de vencimiento](#rn-064)
- [RN-065 — Aviso de deuda vencida](#rn-065)
- [RN-066 — Consulta por establecimiento](#rn-066)
- [RN-067 — Detalle y total del establecimiento](#rn-067)
- [RN-068 — Historial de pagos aplicados](#rn-068)
- [RN-069 — Reasignación de una acreditación](#rn-069)
- [RN-070 — Clasificación por establecimiento](#rn-070)
- [RN-071 — Tipos coexistentes en un establecimiento](#rn-071)
- [RN-072 — Significado del tipo fijo](#rn-072)
- [RN-073 — Inicio de la generación mensual](#rn-073)
- [RN-074 — Generación solo de faltantes](#rn-074)
- [RN-075 — Recordatorio de generación](#rn-075)
- [RN-076 — Generación por período elegido](#rn-076)
- [RN-077 — Emisión durante el mes](#rn-077)
- [RN-078 — Fecha propuesta y edición manual](#rn-078)
- [RN-079 — Indicación de plazo superado](#rn-079)
- [RN-080 — Primer período facturable](#rn-080)
- [RN-081 — Importe inicial de mes incompleto](#rn-081)
- [RN-082 — Honorario posterior al primer mes](#rn-082)
- [RN-083 — Último mes facturable](#rn-083)
- [RN-084 — Importe del último mes](#rn-084)
- [RN-085 — Suspensión antes de emitir](#rn-085)
- [RN-086 — Suspensión después de emitir](#rn-086)
- [RN-087 — Confirmación de reanudación](#rn-087)
- [RN-088 — Períodos después de la reanudación](#rn-088)
- [RN-089 — Corrección de una factura emitida](#rn-089)
- [RN-090 — Corrección con pagos parciales](#rn-090)
- [RN-091 — Excedente por corrección del total](#rn-091)
- [RN-092 — Reapertura por aumento del total](#rn-092)
- [RN-093 — Eliminación de factura duplicada](#rn-093)
- [RN-094 — Corrección manual de importes acreditados](#rn-094)
- [RN-095 — Número de factura de ARCA](#rn-095)
- [RN-096 — Factura sin número de ARCA](#rn-096)
- [RN-097 — Recordatorio de comprobantes incompletos](#rn-097)
- [RN-098 — Incorporación de la factura a la deuda](#rn-098)
- [RN-099 — Datos para completar una factura](#rn-099)
- [RN-100 — Inicio del plazo para facturas](#rn-100)
- [RN-101 — Inicio del plazo para recibos](#rn-101)
- [RN-102 — Datos para completar un recibo](#rn-102)
- [RN-103 — Cierre del recibo completo](#rn-103)
- [RN-104 — Período en la descripción](#rn-104)
- [RN-105 — Recepción de la orden cuando se exige](#rn-105)
- [RN-106 — Generación mientras se espera la orden](#rn-106)
- [RN-107 — Aviso mientras se espera emitir](#rn-107)
- [RN-108 — Número de orden en la descripción](#rn-108)
- [RN-109 — Reutilización de la orden vigente](#rn-109)
- [RN-110 — Orden del período facturado](#rn-110)
- [RN-111 — Comprobantes que usan orden de compra](#rn-111)
- [RN-112 — Diferencias entre establecimientos para las órdenes](#rn-112)
- [RN-113 — Carga opcional de la orden](#rn-113)
- [RN-114 — Edición individual de una descripción](#rn-114)
- [RN-115 — Cambio de descripción habitual](#rn-115)
- [RN-116 — Descripción histórica del período](#rn-116)
- [RN-117 — PDF de la factura](#rn-117)
- [RN-118 — PDF opcional para completar](#rn-118)
- [RN-119 — Contacto del establecimiento](#rn-119)
- [RN-120 — Varias direcciones por establecimiento](#rn-120)
- [RN-121 — Selección de destinatarios](#rn-121)
- [RN-122 — Envío de factura sin PDF](#rn-122)
- [RN-123 — Envío manual del PDF](#rn-123)
- [RN-124 — Consulta del envío](#rn-124)
- [RN-125 — Envío parcial](#rn-125)
- [RN-126 — Reintento selectivo](#rn-126)
- [RN-127 — Pendiente original sin resolver](#rn-127)
- [RN-128 — Corrección de direcciones](#rn-128)
- [RN-129 — Reintento a dirección corregida](#rn-129)
- [RN-130 — Copia adicional de una factura enviada](#rn-130)
- [RN-131 — Confirmación de respuesta recibida](#rn-131)
- [RN-132 — Respuesta referida a varias facturas](#rn-132)
- [RN-133 — Número de ARCA duplicado](#rn-133)
- [RN-134 — Identificación de un recibo](#rn-134)
- [RN-135 — Asignación del número de recibo](#rn-135)
- [RN-136 — Número de recibo duplicado](#rn-136)
- [RN-137 — Numeraciones independientes](#rn-137)
- [RN-138 — Consulta de deuda pagada](#rn-138)
- [RN-139 — Saldo a una fecha pasada](#rn-139)
- [RN-140 — Efecto histórico de un cheque](#rn-140)
- [RN-141 — Fecha del pago que cancela](#rn-141)
- [RN-142 — Establecimiento sin correo](#rn-142)
- [RN-143 — Marca manual de envío externo](#rn-143)
- [RN-144 — Historial y fecha de registro del honorario](#rn-144)
- [RN-145 — Decisión por servicio al generar](#rn-145)
- [RN-146 — Base al corregir un porcentaje](#rn-146)
- [RN-147 — Base de un nuevo aumento](#rn-147)
- [RN-148 — Anticipo anterior a la primera factura](#rn-148)
- [RN-149 — Aplicación manual de anticipos](#rn-149)
- [RN-150 — Aplicación parcial de anticipos](#rn-150)
- [RN-151 — Anticipo visible por separado](#rn-151)
- [RN-152 — Anticipo en el aviso de vencimiento](#rn-152)
- [RN-153 — Fecha de aplicación del anticipo](#rn-153)
- [RN-154 — Fecha de retención informada después](#rn-154)
- [RN-155 — Neto de una factura eventual](#rn-155)
- [RN-156 — IVA de las facturas](#rn-156)
- [RN-157 — Importe de los recibos](#rn-157)
- [RN-158 — Deuda conjunta de facturas y recibos](#rn-158)
- [RN-159 — Diferencias netas y con IVA](#rn-159)
- [RN-160 — Detalle y suma de diferencias](#rn-160)
- [RN-161 — Exclusión de facturas pagadas del aviso](#rn-161)
- [RN-162 — Factura parcialmente pagada en el aviso](#rn-162)
- [RN-163 — Recibos en el aviso de ajuste](#rn-163)
- [RN-164 — Subtotales y total del aviso](#rn-164)
- [RN-165 — Inicio sin deuda histórica](#rn-165)
- [RN-166 — Aviso tras devolución bancaria](#rn-166)
- [RN-167 — Devolución del cheque rechazado](#rn-167)
- [RN-168 — Saldo hasta el reemplazo](#rn-168)
- [RN-169 — Registro del reemplazo](#rn-169)
- [RN-170 — Cancelación de transferencia](#rn-170)
- [RN-171 — Restitución de las aplicaciones de la transferencia](#rn-171)
- [RN-172 — Anticipo sin usar de transferencia cancelada](#rn-172)
- [RN-173 — Anticipo aplicado de transferencia cancelada](#rn-173)
- [RN-174 — PDF opcional del recibo](#rn-174)
- [RN-175 — Envío de recibo sin PDF](#rn-175)
- [RN-176 — Correo de recibos](#rn-176)
- [RN-177 — Fecha histórica de la transferencia](#rn-177)
- [RN-178 — Corrección histórica de una acreditación](#rn-178)
- [RN-179 — Total definitivo según ARCA](#rn-179)
