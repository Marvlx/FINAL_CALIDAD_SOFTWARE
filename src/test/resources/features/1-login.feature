# language: es
Característica: Acceso a Urbano

  Esquema del escenario: Contraseña incorrecta en <navegador>
    Dado que abro Urbano en "<navegador>"
    Y que tengo una cuenta nueva
    Cuando ingreso con una contraseña incorrecta
    Entonces se rechaza el acceso con "Correo o contraseña incorrectos."

    @chrome
    Ejemplos:
      | navegador |
      | chrome    |

    @edge
    Ejemplos:
      | navegador |
      | edge      |

  Esquema del escenario: Correo desconocido en <navegador>
    Dado que abro Urbano en "<navegador>"
    Cuando ingreso con un correo desconocido
    Entonces se rechaza el acceso con "Correo o contraseña incorrectos."

    @chrome
    Ejemplos:
      | navegador |
      | chrome    |

    @edge
    Ejemplos:
      | navegador |
      | edge      |

  Esquema del escenario: Registro duplicado en <navegador>
    Dado que abro Urbano en "<navegador>"
    Y que tengo una cuenta nueva
    Cuando registro el mismo correo otra vez
    Entonces se rechaza el acceso con "Este correo ya está registrado."

    @chrome
    Ejemplos:
      | navegador |
      | chrome    |

    @edge
    Ejemplos:
      | navegador |
      | edge      |
