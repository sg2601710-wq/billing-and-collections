# Sistema de Facturación · Requerimientos funcionales

**Estado:** borrador para revisión. La entrevista inicial definió 32 requerimientos. RF-033 y RF-034 se agregaron después. Las referencias RN remiten a las [reglas de negocio](reglas-de-negocio.md). Las decisiones pendientes y las diferencias respecto de esas reglas se detallan al final.

## Actores y alcance

| Actor | Interacción |
|---|---|
| Persona usuaria | Única operadora. Registra empresas, servicios, comprobantes y cobros, decide aplicaciones y correcciones, consulta saldos y gestiona envíos. |
| Empresa cliente y contactos | Reciben comprobantes, realizan pagos y pueden responder con constancias. No acceden al sistema. |
| ARCA | Proporciona el número, total definitivo y PDF de la factura emitida. La persona usuaria incorpora esos datos. La generación local no emite facturas en ARCA. |
| Servicio de correo | Interviene en el envío manual del PDF desde el sistema. El resultado se registra por destinatario. |
| Bancos, emisores y destinatarios de cheques | Participan en los cobros. La persona usuaria registra transferencias, entregas, depósitos, rechazos y devoluciones. |

## Requerimientos confirmados y criterios de aceptación

### RF-001 · Registrar e identificar empresas

Cada establecimiento tiene su propio registro. «GRUPO ANDINO NORTE» y «GRUPO ANDINO SUR» pueden compartir CUIT. Dos empresas pueden compartir nombre si sus CUIT son diferentes. En alta y edición se bloquea una combinación repetida de nombre y CUIT, ignorando mayúsculas y espacios exteriores del nombre. Se admite el alta sin CUIT si el nombre es nuevo. Si ya existe ese nombre sin CUIT, se completa el registro existente. Al elegir empresa se ven nombre y CUIT.

**Reglas:** RN-001, RN-099 y RN-102.

### RF-002 · Definir los períodos de un servicio permanente

Se puede guardar el servicio sin tipo o primer mes facturable. Un servicio puede llevar factura y recibo en el mismo mes, con un período para cada tipo. Dos períodos del mismo tipo no pueden compartir meses. Sin primer mes no genera pendientes ni aviso por esa omisión. Si en julio se indica mayo como inicio, aparecen mayo, junio y julio cuando corresponda. Al comenzar a usar el sistema se elige desde qué mes gestionar cada servicio sin incorporar deuda histórica.

Para finalizar alcanza con indicar el último mes facturable. Si existe un comprobante local de un mes posterior, se avisa y se conserva hasta que la persona decida eliminarlo. La reanudación se confirma manualmente por su mes efectivo, que se puede corregir. Si el regreso se corrige de mayo a junio y mayo estuvo suspendido por completo sin comprobante generado, mayo desaparece del recordatorio.

**Reglas:** RN-004, RN-072, RN-080 a RN-088 y RN-165.

### RF-003 · Identificar empresas incompletas

Una empresa figura como «Incompleta» si falta CUIT, clasificación o ambos. El listado indica qué falta y permite filtrar las incompletas. Una empresa puede registrarse antes de cargar servicios. Una empresa exclusivamente eventual puede clasificarse como «eventual».

Una empresa eventual solo admite trabajos eventuales nuevos. Para clasificarla como eventual, sus servicios permanentes deben tener indicado el último mes facturable, y se conservan como historial. Si alguno no lo tiene, se bloquea el cambio y se indica cuál es.

**Reglas:** RN-001, RN-013, RN-070 a RN-072, RN-099 y RN-102.

### RF-004 · Registrar trabajos eventuales

La persona usuaria escribe la descripción del trabajo y puede completar el importe después. La generación eventual se inicia por separado de la mensual. Un trabajo solo registrado queda fuera de los pendientes mensuales: se muestra en una sección aparte de «Generar comprobantes», «Trabajos eventuales sin comprobante», y se genera de a uno. También suma en el aviso de pendientes de generar de la pantalla inicial. Un comprobante generado con datos faltantes aparece en «Pendientes de completar». Se propone la fecha actual, editable. No se exige fecha de prestación ni período.

Al generar se conoce el tipo de comprobante. Para una factura se muestran neto, IVA del 21 % y total. Para un recibo el importe cargado es el total. Si el trabajo se reasigna, pasan juntos el trabajo y el comprobante, con su PDF y pagos.

**Reglas:** RN-003, RN-010 a RN-015, RN-097, RN-104 y RN-155 a RN-157.

### RF-005 · Modificar la clasificación

La persona usuaria puede cambiar manualmente la clasificación. Un registro puede tener servicios permanentes con factura y con recibo a la vez. Un trabajo eventual adicional mantiene esa condición aunque cambie la clasificación del establecimiento.

**Reglas:** RN-010, RN-013 a RN-015 y RN-070 a RN-072.

### RF-006 · Generar comprobantes mensuales

«Generar comprobante» crea registros locales de facturas y recibos fijos. Permite generar todos los faltantes, un período o una selección de varios períodos. Conserva los existentes. Cada comprobante mantiene su servicio, período y fecha editable. Con ajustes pendientes, se revisa del mes más antiguo al más reciente y se decide por servicio, tipo y mes si actualizar, mantener el honorario o saltear el comprobante. Se puede seguir con los demás.

- Con suspensión parcial, el pendiente se muestra pero su generación es manual. Se puede quitar y restaurar el recordatorio. Con suspensión total se puede completar o eliminar el registro ya generado.
- Cada servicio, tipo y período tiene su propio pendiente. Si el servicio lleva factura y recibo, generar uno no cubre el otro. Una factura reasignada a un servicio «fija recibo» no cubre el recibo del mes. Se advierte antes de confirmar. Rige también en sentido inverso.
- Si el primer y último mes facturable coinciden y la prestación fue parcial, se propone el honorario completo, editable solo para ese comprobante.
- El nombre y CUIT se toman de «Empresas». Antes de la emisión reflejan sus correcciones. Al cargar el número de ARCA o asignar el número propio de recibo se conservan los datos de ese momento. Un CUIT vacío se completa al cargarlo en la empresa. Si esto completa varios comprobantes, el aviso identifica cada uno por tipo y número.
- La descripción es obligatoria tanto en facturas como en recibos. Se pueden guardar datos parciales. Al guardar el último obligatorio, el comprobante queda completo. Facturas y recibos tienen numeraciones independientes. Se bloquean duplicados dentro de cada tipo.
- Un ajuste posterior conserva el importe del comprobante ya generado. Los incompletos quedan fuera del aviso de diferencias.

**Reglas:** RN-002 a RN-009, RN-041, RN-044 a RN-045, RN-073 a RN-088, RN-095 a RN-107, RN-133 a RN-137 y RN-145.

### RF-007 · Reconstruir la deuda a una fecha

La consulta muestra el saldo al cierre del día elegido según las fechas efectivas. La factura incorpora deuda al quedar completa por primera vez. Los 30 días de vencimiento inicial cuentan desde la carga del número de ARCA. Para el recibo cuentan desde que queda completo.

- Una factura fechada el 31 de marzo que se completa el 2 de abril incorpora deuda el 2 de abril. Si, en cambio, después de completarla se corrige expresamente su emisión al 31 de marzo, la deuda cuenta desde esa fecha y vence el 30 de abril. Rige también para recibos.
- Corregir solo un dígito del número conserva el vencimiento.
- Si un comprobante completo está impago, puede borrarse su descripción. Vuelve a incompleto conservando deuda y vencimiento y puede figurar en ambos avisos. Antes de aplicarle un cobro o retención debe completarse la descripción. Si tiene pagos, se bloquea el borrado de la descripción.

**Reglas:** RN-016 a RN-019, RN-064, RN-098 a RN-101, RN-138 a RN-141, RN-153 a RN-154 y RN-177 a RN-179.

### RF-008 · Corregir la fecha de un pago

Si la nueva fecha es anterior a la emisión, se identifica el comprobante afectado, se explica la diferencia y se permite guardar. Una transferencia compartida conserva una única fecha en todas sus aplicaciones. La corrección de un cheque o transferencia afecta el histórico desde la fecha corregida.

Si una factura de $100.000 tiene un pago de $40.000 corregido al 30 de marzo, al 31 de marzo figura con $60.000 pendientes aunque la factura se completara el 2 de abril. Si el pago cubría el total, figura pagada el 30 de marzo.

**Reglas:** RN-020, RN-056 a RN-060, RN-068, RN-139 a RN-141 y RN-177.

### RF-009 · Eliminar comprobantes

Se pueden eliminar facturas y recibos incompletos o completos. Si era el único del servicio, tipo y período, vuelve a faltar cuando ese mes siga siendo facturable. Si estaba suspendido todo el mes, queda fuera del recordatorio. Se informa qué pagos resultan afectados.

Una transferencia o cheque se conserva y el importe liberado queda disponible. Un efectivo exclusivo o una retención exclusiva se eliminan con el comprobante tras el aviso. Un efectivo compartido se conserva y libera solo la parte correspondiente. Las acreditaciones a otros comprobantes se mantienen.

**Reglas:** RN-025, RN-056 a RN-057, RN-063, RN-074, RN-085 y RN-093 a RN-094.

### RF-010 · Modificar o eliminar transferencias

Si aumenta el importe, el adicional queda disponible. Si se reduce, se recalculan disponible y acreditaciones. Al reducir de $100.000 a $70.000 una transferencia con $80.000 aplicados y $20.000 disponibles, el disponible queda en cero y se restituyen $10.000 de deuda. Si afecta a varias facturas, la persona distribuye el faltante.

Al eliminar la transferencia se conservan las facturas y vuelven a quedar pendientes todas sus aplicaciones, incluidas las realizadas después con su anticipo. Se retira únicamente el disponible originado en esa transferencia.

**Reglas:** RN-020, RN-025 a RN-027, RN-056, RN-069, RN-094 y RN-170 a RN-173.

### RF-011 · Eliminar cheques

Se pueden eliminar incluso depositados o entregados. Se restituyen los saldos aún cubiertos y se retira su anticipo disponible. Si el rechazo ya había restituido la deuda, eliminar el cheque no vuelve a aumentarla.

**Reglas:** RN-028 a RN-032 y RN-057 a RN-058.

### RF-012 · Registrar ajustes de honorarios

Se admiten porcentaje o importe manual para ajustes previstos y fuera de fecha. Antes de guardar se muestran el valor anterior y el nuevo con precisión completa. Reemplazar un ajuste del mismo servicio, tipo y mes requiere aviso. Cancelar conserva la entrada previa y su fecha. Una corrección recalcula aumentos porcentuales posteriores y conserva los importes manuales. La próxima fecha de ajuste es opcional.

La factura y el recibo de un servicio tienen historiales de honorarios separados. El honorario de la factura es neto y el del recibo es el total. La próxima fecha de ajuste es una sola por servicio y queda cumplida cuando todos los tipos que se facturan tienen un honorario vigente desde ese mes o uno posterior. No se admite una próxima fecha en un mes ya cubierto por esos honorarios.

**Reglas:** RN-034 a RN-049 y RN-144 a RN-147.

### RF-013 · Enviar comprobantes y consultar sus envíos

El envío desde el sistema requiere comprobante completo y PDF. Se seleccionan inicialmente todos los correos del establecimiento y se pueden deseleccionar. En un reintento se seleccionan solo los fallidos. El motivo conocido aparece junto a la dirección. Se puede corregir el contacto desde el aviso y actualizar los pendientes del mismo establecimiento. El estado pasa a «Enviado» al resolverse el último destinatario seleccionado.

- El correo lleva el asunto «Factura de servicios» o «Recibo de servicios», un texto fijo que pide confirmar la recepción y avisar cuando esté disponible el pago, y la imagen de la firma.
- Un envío externo puede marcarse aunque falten datos locales, PDF o direcciones. Se registra la fecha y hora de la marca. Si había fallos concretos, se resuelven por dirección. Un cierre manual se puede reabrir.
- Reemplazar el PDF deja la nueva versión pendiente para todos los contactos actuales. Si se elige solo uno y tiene éxito, queda enviada. También puede marcarse el envío externo.
- Se pueden cargar varios PDF juntos. Cada uno se adjunta al comprobante cuyo tipo, número y CUIT figuran en su texto, sin reemplazar un PDF anterior. Los que no se pueden asociar se muestran con el motivo, para indicar a mano de qué comprobante son.
- Se pueden enviar juntos todos los comprobantes completos, con PDF y pendientes de envío. Antes se muestran con sus destinatarios y se puede quitar cualquiera. Cada comprobante va en su propio correo, con las mismas reglas del envío individual.
- El historial distingue destinatarios exitosos y cierres manuales. Muestra fecha y hora, dirección utilizada cuando corresponda, nombre del archivo y marca «Anterior» o «Actual». Solo se abre la versión actual. No se exige mostrar los intentos fallidos ya resueltos.
- Reasignar a SUR un comprobante enviado a NORTE lo devuelve a «Pendiente de envío» para los contactos de SUR. El historial conserva las direcciones que recibieron el envío anterior.

**Reglas:** RN-117 a RN-130, RN-142 a RN-143 y RN-174 a RN-176.

### RF-014 · Registrar recepción de una constancia de pago

Se marca la recepción manualmente por comprobante aunque no figure enviado. Si el correo cubre varios, se marca cada uno. Se puede quitar una marca errónea. La marca no acredita dinero ni exige guardar el archivo recibido.

**Reglas:** RN-131 a RN-132 y RN-176.

### RF-015 · Consultar deuda por empresa registrada

La consulta es individual por establecimiento. Muestra saldo pendiente, parte vencida, anticipo disponible y detalle al día elegido. Los pagados se incluyen a pedido. Si una factura se pagó en abril, en marzo figura pendiente sin mostrar el pago futuro. Desde el histórico se puede abrir la situación actual del mismo comprobante. El cobro se inicia en la vista actual.

**Reglas:** RN-019, RN-064 a RN-068, RN-138 a RN-141, RN-151 a RN-152, RN-158 y RN-177 a RN-178.

### RF-016 · Registrar y distribuir transferencias

Se registra número de operación, fecha editable propuesta en el día, importe, banco de origen, banco y tipo de cuenta de destino. Se bloquea en alta o edición la coincidencia de banco de origen y número con otra transferencia vigente. Una cancelada no bloquea.

La distribución se propone y requiere confirmación. Incluye facturas y recibos pendientes del establecimiento elegido, empezando por la fecha de emisión más antigua. Entre facturas empatadas se propone el menor número de ARCA. Entre factura y recibo de igual fecha se propone primero la factura. Se puede cambiar la propuesta o guardar todo como anticipo.

La búsqueda admite número de factura, nombre y fecha de emisión solos o combinados. Muestra número, emisión, nombre, CUIT, importe total y saldo pendiente. Se excluyen los pagados. Cuando el CUIT identifica varios establecimientos, la persona elige a cuál relacionar el cobro.

**Reglas:** RN-020 a RN-027, RN-054 a RN-056, RN-061, RN-063, RN-148 a RN-152, RN-170 a RN-173 y RN-177.

### RF-017 · Registrar observaciones internas

Se pueden agregar o editar observaciones internas en facturas y recibos, incluso después de completarlos. Por ejemplo, se puede aclarar por qué se eligió un establecimiento para una transferencia que solo identificaba el CUIT.

**Regla relacionada:** RN-024. El alcance se confirmó en la entrevista.

### RF-018 · Aplicar y corregir anticipos

Desde la factura pendiente se eligen establecimiento de origen, anticipo e importe. Se admiten varios anticipos y el uso entre establecimientos del mismo CUIT. Si se intenta tomar más de lo disponible en uno, se bloquea y se informa. Si la suma supera la deuda, se reduce desde el último seleccionado hacia atrás y se pide nueva confirmación. Se puede deshacer o editar una aplicación sin afectar las demás, con efecto desde la fecha original.

Un anticipo de NORTE permanece disponible allí hasta aplicarlo. En la factura de SUR se identifica como «Anticipo», se muestra el importe aplicado y se puede expandir su origen. Para transferencias y cheques se consulta el detalle de la operación, incluido el número de operación o cheque. Para efectivo se consulta el historial de aportes del saldo utilizado.

**Reglas:** RN-025 a RN-027, RN-069, RN-148 a RN-153 y RN-178.

### RF-019 · Registrar y seguir cheques

Se identifican número, banco, CUIT emisor, importe, fecha de cobro, empresa que lo entrega, destino y aplicaciones. Puede quedar «Pendiente de liquidación», depositarse en cuenta propia o entregarse a un destinatario registrado o escrito libremente. Se puede corregir directamente el destinatario o deshacer la entrega. Al volver a poder de la persona usuaria se quita el destinatario de la entrega.

Al marcar rechazo se restituye la deuda una sola vez. La devolución registra destinatario y conserva «Rechazado». Se puede corregir un rechazo erróneo. Si una factura ya se pagó por otro medio, se avisa y lo liberado queda disponible. Si conserva deuda parcial, se propone cubrir el saldo y dejar el resto como anticipo, sujeto a confirmación. El cheque de reemplazo se registra como un pago nuevo, sin enlazarlo con el rechazado. Si se reemplaza mediante transferencia, alcanza con registrar el cobro.

**Reglas:** RN-028 a RN-033, RN-057 a RN-060, RN-140 y RN-166 a RN-169.

### RF-020 · Avisar sobre cheques pendientes de liquidación

El recordatorio corresponde a cheques en poder de la persona usuaria al cumplirse los 20 días corridos desde la fecha de cobro según RN-033. Un cheque rechazado sale del recordatorio y puede encontrarse en «Pagos» por tipo y estado. No genera un aviso independiente de devolución.

**Reglas:** RN-033 y RN-166 a RN-167.

### RF-021 · Consultar pagos

Desde «Pagos» se filtra por «Empresa» buscando en cualquier parte del nombre. Se combina con tipo y fechas. Al elegir «Cheque» se habilita estado. Fecha de cobro y de registro del cheque son opcionales y combinables. Para transferencias se busca por fecha de operación y para efectivo por recepción. Cada fecha admite mes o intervalo.

Una transferencia compartida aparece una vez. Al expandirla se ven aplicaciones, disponible y descartado cuando corresponda. Un cobro exclusivo acompaña al comprobante reasignado. Si una transferencia de NORTE cubría dos facturas y solo una pasa a SUR, la transferencia sigue figurando en «Pagos» de NORTE y su acreditación se consulta desde la factura de SUR.

**Reglas:** RN-053 a RN-063, RN-068, RN-140, RN-151 y RN-177.

### RF-022 · Registrar cobros en efectivo

Un cobro puede distribuirse entre varios comprobantes. Tiene una única fecha, la de recepción, propuesta en el día y editable. Determina su efecto histórico. Los cobros se consultan individualmente. El efectivo no aplicado forma un saldo acumulado por establecimiento.

Desde la factura se puede aplicar ese saldo, incluso entre establecimientos del mismo CUIT. Al expandir la aplicación se ven los cobros que formaban el saldo en ese momento, fecha, importe recibido, aporte al anticipo y cuánto se aplicó. No se incluyen aportes posteriores ni cobros de un saldo anterior ya agotado.

**Reglas:** RN-020, RN-025 a RN-027, RN-061 a RN-063, RN-068, RN-139 y RN-149 a RN-153.

### RF-023 · Registrar y corregir retenciones

Se registran en facturas y recibos, junto al cobro o después. Se consultan en su detalle. Un certificado compartido se carga por separado en cada comprobante. El número de transacción es opcional. Repetirlo en la misma factura genera un aviso que se puede confirmar. Dos cargas sin número por igual importe también generan aviso.

Se puede corregir, eliminar o reasignar todo o parte, incluso entre distintos CUIT y tipos de comprobante. Se conserva el efecto desde el registro original. El destino debe tener descripción antes de confirmar el traslado. Si vuelve a quedar deuda en origen, conserva su vencimiento.

Si hay $10.000 pendientes y se cargan $15.000, se avisa y se permite guardar. El detalle muestra $15.000 registrados, $10.000 aplicados y $5.000 excedentes. Si una corrección del mismo comprobante genera $3.000 adicionales de deuda, se cubren con ese excedente y quedan $2.000. Se conserva la fecha original de la retención. El uso del excedente en otro comprobante queda pendiente.

**Reglas:** RN-052 a RN-053, RN-069, RN-094, RN-139, RN-154 y RN-178.

### RF-024 · Corregir totales y resolver diferencias

Corregir el total conserva número y pagos. Un faltante de hasta **$5 inclusive por comprobante** se puede aceptar o dejar pendiente. El detalle distingue importe recibido y diferencia aceptada. Si se aceptan el 15 de mayo los centavos faltantes de un pago del 10, la fecha de pago es el 10 y al cierre del 12 ya figura pagado. Si se los deja pendientes, aparecen como vencidos cuando corresponda.

El excedente de un cobro puede conservarse, descartarse o repartirse sin límite de descarte. Se conserva el total recibido. Se puede elegir de qué transferencia liberar cada parte y corregir la decisión con efecto histórico. Por ejemplo, una transferencia conserva $90.000 recibidos aunque el detalle muestre $85.000 aplicados y $5.000 descartados. El excedente de una retención se trata en RF-023.

**Reglas:** RN-016 a RN-019, RN-050 a RN-051, RN-089 a RN-094, RN-138 a RN-141 y RN-179.

### RF-025 · Consultar y atender pendientes al ingresar

Se distinguen pendientes de generar, pendientes de completar y deuda vencida. Para generar se muestran empresa, servicio, tipo, período, fecha propuesta y demás datos disponibles. Se puede seleccionar y generar desde allí. Para completar se muestran los datos faltantes. Se pueden guardar avances y generar otro mes aunque el anterior siga incompleto.

La deuda vencida se agrupa por establecimiento, con anticipo separado. Al abrirla aparecen solo vencidos, con tipo, número, emisión y saldo. Desde allí se puede cobrar o aplicar un anticipo. Al cobrar se propone el saldo pendiente, editable. Tras confirmar, el detalle permanece abierto con saldos actualizados.

**Reglas:** RN-005 a RN-009, RN-064 a RN-067, RN-073 a RN-079, RN-096 a RN-103, RN-106 a RN-107, RN-151 a RN-152 y RN-158.

### RF-026 · Gestionar órdenes de compra por servicio

Se puede registrar por adelantado la orden y su primer período de vigencia. Generar abril en mayo usa la orden de abril. Un comprobante ya generado conserva el texto salvo edición manual. Los acuerdos pueden variar por servicio. El número de orden es opcional para completar la factura.

**Reglas:** RN-105 a RN-113.

### RF-027 · Gestionar descripciones habituales

La descripción de cada comprobante mensual se arma automáticamente con el nombre del servicio, el período y, en las facturas, la orden de compra vigente si la hay. Por ejemplo: «Servicios profesionales correspondientes al período 12/2026 según orden de compra OC-200». Antes de generar se puede ver cómo saldría la del mes en curso.

La descripción habitual es opcional y reemplaza solo al nombre del servicio. Al agregarla se propone ese nombre, editable. Se elige el primer mes desde el que rige un texto. Al generar un mes anterior se toma la descripción vigente entonces. Cambiar la descripción habitual conserva el texto de los comprobantes ya generados. Una edición individual afecta solo al comprobante elegido.

**Reglas:** RN-104, RN-108, RN-110 a RN-111 y RN-114 a RN-116.

### RF-028 · Completar y corregir comprobantes emitidos

Guardar el total propuesto confirma el importe de ARCA. Si difiere, se ingresa el de ARCA y se conserva ese único total. Se permite corregir un número, incluso con pagos, respetando la unicidad por tipo. Se puede corregir establecimiento y servicio conservando acreditaciones y PDF. La consulta histórica muestra el establecimiento corregido.

Si ya existe otro comprobante del mismo tipo, servicio y período, se muestran ambos y se bloquea la reasignación hasta resolverlo. Puede elegirse un servicio de distinto tipo tras advertir que el comprobante mensual acordado seguirá pendiente.

**Reglas:** RN-002 a RN-003, RN-074, RN-089 a RN-099, RN-101 a RN-103, RN-133 a RN-137, RN-155 a RN-157 y RN-179.

### RF-029 · Consultar el historial de honorarios

Cada ajuste muestra fecha de modificación editable, valor anterior, nuevo y porcentaje cuando corresponda. Corregir un ajuste deja una sola entrada. Se puede corregir únicamente la fecha visible sin cambiar vigencia, importes ni porcentaje.

**Reglas:** RN-035, RN-039, RN-042, RN-047, RN-144 y RN-146 a RN-147.

### RF-030 · Revisar diferencias por ajustes retroactivos

El aviso se puede reconsultar y permite abrir cada comprobante. Para facturas se muestra la diferencia neta y con IVA. Para recibos se muestra una diferencia sin IVA. Una corrección parcial deja visible solo la diferencia restante. Se excluyen comprobantes totalmente pagados y pendientes de completar. Un pago parcial mantiene la diferencia de honorario completa. Se puede quitar y reincorporar un comprobante mientras tenga deuda y diferencia. El detalle es individual, sin subtotales ni suma general.

Al corregir desde el aviso se propone el nuevo total de factura con IVA, que se puede aceptar o reemplazar por el total de ARCA. Si se resuelve toda la diferencia, el comprobante sale del aviso aunque conserve saldo por cobrar.

**Reglas:** RN-036, RN-043, RN-159 a RN-164 y RN-179.

### RF-031 · Buscar y consultar comprobantes

Se puede buscar por fecha de emisión (mes o intervalo) o por período facturado, usados por separado. Ambos admiten el filtro «Empresa» por nombre parcial. «GRUPO ANDINO» encuentra NORTE y SUR y «SUR» encuentra solo el registro cuyo nombre contiene ese texto. Los eventuales sin período aparecen por emisión.

Buscar solo el número muestra factura y recibo si coinciden, identificados por tipo. Desde el resultado se abre el PDF vigente. La lista de pendientes se ordena por emisión más antigua y luego por nombre de empresa.

**Reglas:** RN-012, RN-067, RN-078, RN-104, RN-117, RN-133 a RN-137 y RN-174.

### RF-032 · Registrar servicios y cambios de contratación

Se identifica el servicio por nombre. En el mismo establecimiento se muestra el servicio existente y se bloquea el alta duplicada, ignorando mayúsculas y espacios exteriores. Una recontratación reutiliza el servicio y conserva los meses sin prestación fuera de los pendientes.

Se pueden fijar nuevo honorario y tipo desde el período elegido, modificar directamente la vigencia de un cambio programado o cancelarlo. Si una factura local ya existe y desde ese mes corresponde recibo, la factura se conserva y el recibo queda pendiente.

**Reglas:** RN-003 a RN-004, RN-038, RN-041, RN-070 a RN-072 y RN-080 a RN-088.

## Requerimientos agregados después de la entrevista inicial

### RF-033 · Exportar comprobantes a Excel

La persona usuaria puede generar un archivo de Excel con las facturas y los recibos completos cuya fecha de emisión esté entre una fecha desde y una fecha hasta, ambas incluidas. Si hay comprobantes incompletos en esas fechas, se informa cuántos quedan afuera antes de generar el archivo.

- Hay una fila por comprobante, ordenadas por fecha de emisión, con tipo, número, fecha de emisión, período, nombre de la empresa, CUIT, descripción, neto, IVA, total, total cobrado, retenciones, diferencia aceptada, saldo pendiente y estado (pendiente, vencido o pagado). El total cobrado no incluye las retenciones ni la diferencia aceptada.
- En los recibos, neto e IVA quedan vacíos. En los trabajos eventuales, el período queda vacío.
- Al final se agrega una fila con la suma de los importes.
- Los datos de cobro corresponden al día en que se genera el archivo.

**Reglas:** RN-012, RN-017, RN-052, RN-064, RN-099, RN-102 y RN-155 a RN-158.

### RF-034 · Generar reportes de deuda de las empresas

La persona usuaria puede generar un reporte de lo que deben las empresas al cierre de un día, de una empresa o de todas las que tienen deuda. Muestra cada factura y recibo con saldo pendiente y su detalle: número, emisión, vencimiento, descripción, importes, cobros, retenciones y saldo. El anticipo disponible se informa aparte, sin descontarlo.

- En Excel hay una hoja «Resumen» con el total de cada empresa y una hoja por empresa, con el formato de la cuenta corriente que usaba la persona usuaria: cada comprobante, debajo sus cobros y el saldo acumulado.
- En PDF cada empresa empieza en una página nueva y lleva la firma, para poder enviárselo.

**Reglas:** sin regla de negocio asociada por el momento.

## Pendientes de validación y cobertura

| Estado | Tema | Decisión pendiente |
|---|---|---|
| Pendiente por decisión expresa | RF-023 · Excedente de retención | Validar si puede usarse en otro comprobante. Hasta entonces ningún criterio exige convertirlo en anticipo. Corregir una asignación equivocada sí está confirmado. |
| Cobertura parcial | RF-019 · RN-058 | La regla distingue el anticipo aún disponible del ya aplicado a otra factura. Se confirmó restituir la deuda una sola vez. Falta ratificar si la restitución del anticipo ya aplicado exige intervención manual. |
| Flujo sin validación funcional específica | RF-016 · RN-170 a RN-173 | Se confirmó eliminar transferencias y excluir las canceladas del bloqueo de duplicados. Falta validar el flujo específico para marcar una reversión bancaria como cancelación y conservar esa condición. |

**Reglas sin correspondencia temática:** ninguna de las RN-001 a RN-179. La referencia a una regla no implica ratificación de todo su texto. El aviso de días de atraso (RN-065), el plazo de 20 días para cheques (RN-033), la excepción al aviso por corregir un ajuste (RN-043) y la espera de una orden (RN-105 a RN-107) provienen de la especificación de reglas.

## Ambigüedades y contradicciones para conciliación documental

| Reglas | Decisión de la entrevista |
|---|---|
| RN-022 y RN-055 | En empates se establece un criterio para sugerir la distribución, con confirmación manual. En transferencias la coincidencia de banco de origen y número con una vigente bloquea el registro. |
| RN-032, RN-166, RN-167 y RN-169 | Para depósito propio alcanza con marcar el destino. Un rechazo no reactiva el recordatorio ni genera uno de devolución. Al devolver se registra destinatario sin motivo adicional. El cheque de reemplazo se registra como un pago nuevo, sin enlazarlo con el rechazado. |
| RN-050 y RN-051 | El excedente de un cobro queda a decisión manual sin límite de descarte. El faltante aceptable pasa a $5 inclusive por comprobante y exige decisión de la persona usuaria. |
| RN-052, RN-053 y RN-154 | La retención reduce deuda, se distingue de los medios de pago y se desglosa en el comprobante. Su efecto comienza en la fecha de registro. Una corrección conserva esa fecha. |
| RN-073 y RN-076 | «Generar comprobante» admite uno o varios períodos, todos los faltantes o una selección. |
| RN-098 a RN-103 | Para incorporar deuda por primera vez se requiere completitud. Borrar después la descripción de un comprobante impago conserva la deuda. Corregir la emisión puede cambiar retroactivamente el inicio de deuda y el vencimiento. |
| RN-099 y RN-102 | La descripción se agrega a los datos obligatorios para completar facturas y recibos. |
| RN-130 | Una copia adicional se envía por fuera. Si se reemplazó un PDF erróneo, el corregido sí puede enviarse desde el sistema. |
| RN-140, RN-177 y RN-178 | Para cheques y transferencias se distingue el registro inicial de la corrección expresa de fecha o destino. Las correcciones pueden modificar la consulta a un cierre anterior. |
| RN-160 y RN-164 | Se conservan diferencias por comprobante, netas y con IVA para facturas. Se descartan los subtotales y la suma general del aviso. |

**Aprobación:** pendiente de revisión por la persona usuaria.
