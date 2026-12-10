# language: es
Característica: Compra en Urbano

  Esquema del escenario: Compra completa en <navegador>
    Dado que abro Urbano en "<navegador>"
    Y que tengo una cuenta nueva
    Cuando ingreso con mis credenciales
    Entonces puedo comprar dos polos y un jogger por S/ 149.70

    @chrome
    Ejemplos:
      | navegador |
      | chrome    |

    @edge
    Ejemplos:
      | navegador |
      | edge      |
