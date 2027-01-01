package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Base64;
import java.util.function.IntBinaryOperator;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/** The drops as they look in the game, as models out of cubes for the drop scenes. */
final class Textures {
    // Heads from textures.minecraft.net: the upper part of the skin, with the head and what it wears over it.
    static final String WARDEN_HEART = "iVBORw0KGgoAAAANSUhEUgAAAEAAAAAQCAMAAACROYkbAAAAXVBMVEUAAADw3fn06fv89f+QJiZ5EEeLF1SuPj2DGzebLUpuKSm7REpQFRXLpulnDDzcenrOXGKQJUHUVFQ1CDxFDk4/DUjo3u/UrfItBzTpzv4nBy3NxdG4sbwXIB8VHR3MNqteAAAAH3RSTlMA////////////////////////////////////////R0mdFQAAAaFJREFUeNp1k4ty4jAMRS8gW7YV/Ag0Zdvd/f/P7JWZtruBajw24ViP6CrA4Xg8nU6QEDVllSKqJmU5nzHX5wlMDtw5vv4/uDtNQ219JCVXXaXQw+38eZLzSIodx/Fyub5cX05qqm1kx9YbU+xMfXvGt8vr5fp6PYbYzDyKmllX2VcQoh+PHNvt141rC7XHaE1X7X5j3QdARYx45Dhst7e323Zg5BoYWVZWyFrwxJ7y99/T3s1CEHEV/MrjKwz8x/FVAf78dcNihIvIUoqsTPQgY4bA1+T4lpGyxapaiol7y4zCTGJ5WAwC58gjj+ntyzn7OTmQk4XI5ppPQKEjt5W7aRrUPucEFyCNxFBwjjvHnTN25AgxgujaWBx/NPV72mMIdWQ4R6L/jmNyzkaoybqXxfb6lLVu3gSK4v5sXoV1H+EnnJ1hbV6Ah6S8/i7U2VPU6u4pDU7AD5yjycJS7s7lPmOMbEzgDp3OnP2U8QOf/l6Z81LmDZ3tI/fn1rvJnN9vzo/iX05aXDJqt8wrMlMR85ld9e8Wk0/9dc7f5NORHB+Prx7rW0KQGQAAAABJRU5ErkJggg==";
    static final String WARDEN_CORE = "iVBORw0KGgoAAAANSUhEUgAAAEAAAAAQBAMAAABUyWQaAAAAHlBMVEUAAACfmpnt6+u7t7XY1dWMhYTi39/8+voeHiMpKi6Z2/4GAAAACnRSTlMA////////////fokUVgAAAQlJREFUeNp9kDFKA0EYhb/5M25pZoJgFwcJiNgIucAYsLKxFgJewRvYegvPYC2yN0gqy82ItjGTVBbrjIXZVSHxVY//ffw8Xgegd3LM+dH84pm1ivG0sRoAA3VJ2Rypf6wAOBDEsUnSmNJJ/S+wTS3gQ9LtdefyLxAgkcL2DxKz0177TYC2h6RX4Mn1H3uqH2e/0+LqXkQt5dSojusahzLfQY7tHuJ2IVZVhhcZOBnBkOJm/5phs2R2i7fb5ceDxG4yBFC+vANt2pIWH7PGQoYIE7Xn9ZmZA+LQrFbpE6aBA1gApJgh5rDuUAGlUTVQBWsT5Mk7zObrnuJDCihDCkmPrB0A6JjbTb4AyOBZUkeI72EAAAAASUVORK5CYII=";
    static final String SHREDDED = "iVBORw0KGgoAAAANSUhEUgAAAEAAAAAQBAMAAABUyWQaAAAAFVBMVEUAAAAYsKAQyMAI2LAY+NiQ+Oj4+Ph3uCj2AAAAB3RSTlMA////////pX+m+wAAAKNJREFUeNp9jksKg0AQBat1yGdljydQ738mE7PMQsesTCB2FiqMRnxQ0DyKRwtArlgAOqYkhbbN3DkABSFKZar93CXsZPRyX+5dIfdeD4VO8Mvt9gRrv7fDhSR0xUoIG6G2UAcwAJcr1oOJTjSljQ9AchtfpY1OQWIqMnUrtg+WtDF/T5oQYlKGdT6Xsz0j0ut2IpzCEPEn6Nv6LEL8dsCb9RE/2oFxDLhkqCkAAAAASUVORK5CYII=";
    static final String JUDGEMENT_CORE = "iVBORw0KGgoAAAANSUhEUgAAAEAAAAAQCAMAAACROYkbAAACWFBMVEUAAADDwsLIx8dLSkcMDAwaGhpQT0zHxsbBwMDAv7/Ozc1HRkNNTElXVlJWVVHR0ND19fWTkIiin5f09PP4+Pf29vX///7LysoiIiIVFRUdHR3Qz8/FxMQuLi4WFhYODg4kJCS/vr7NzMzd3dzY2Nf5+fiWk4uRj4fa2tnb29rk5OP8/PuVkorT09JOTUoYGBjGxcVUU1AgICDMy8uloZmdmpL6+vnX19aVkougnZTm5uXEw8PJyMgfHx8XFxcTExO7uroZGRkPDw8NDQ0hISG9vb339/aempL19fT9/fyfnJShnpbi4uFEQ0AKCgoRERFTUk9ISEXj4+KkoZmZlo7Z2djg4N+TkImmo5vU1NPCwcEGBgYpKSkFBQUvLy+gnZWlopqno5vV1dS+vb1GRUMeHh5HRkTPzs7KyckLCwslJSWUkorS0tKem5PQzs68u7sUFBT7+/qSj4dMS0i9vLxDQj8tLS0oKCh8fHszLBk1LhoqJRUvKRc5MhwrJRVqammjoJdIR0UcHBxJSEUAAADLyclZWFT+/v17e3p9fXyin5akoJjR0dBYV1Q0NDQxMTFHR0SMAAAmJiY4ODgnJycQEBBTUU55eXh0dHObmJCcmZEsLCwrKyvULy9RUE05OTkDAwNLSkj39/f5+fmWlIwJCQlPTks2NjZFREISEhIHBwdSUU7f396TkYlJSEZDQkAwMDBWVVJ3d3bX1tZ7e3nh4eChnpVDQ0ABAQHNy8sICAhKSUbc3Nual5DPzc0bGxt1dXQtKBYnIhM6MxwwKhckIBKYlY2UkYlrHDljAAAAyHRSTlMA/////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////+3Drg0AAALkSURBVHjaZZP5VxJRFMcfQzADUlbIHYaBZEYnWQpBAytAQYmwDVuoQM2KCLQSLbJ9J2nV1Gwl23fb971s+7cayNPpMPeXe+77nvd5793vfQiNhwgTT5BIcUImL1JMnFSMI0FMnjJVmcslKgChiki5mpqgoWWEVjetVM+whXpZOTe9QmkwmsrNFTNgpkkA0NKWSolYJLPSNqpKWi0r1I0qmGV3gLEGYPYcgLkCgNPlrq2TiBinx1vf4JunLdRNfrDPh4DBpGpcsDAAiwQAl2fxkmBTtRyni2q9SzGyUF8G3PIVKn9opR9WrQYICwBYRF/X3EIyJOMLtq7B6EI97Ie2tQA15QBt6wDWCwBRZkNzbCMTFyU07fUdCVehvt6g2mQHk2HzTG6LnTOGBIBiMlbbHCM72aQ62FUVsQp9gnH7urfOMP+3TETpbWKcjjNynBBZrak4Q2yXJpLJpKxHU7nDQ/AbG4H3f+eu3Xv27tt/gK+5vyA4WJHLWuzQ4Y4jTCLuSvNB0tqjTVWxXtLpTBVR1LYEizKAe1RwDOEBUHaz6HjGL4tzDhQywomTEDqFTmskff2Hu87Y0gN8tB4RTxsc0rm9FoXl7HB7zzkpp0wihJ/Xdld7aE8cA/mFCEJJDmoC5ouXYFEISS63BLP9EkqaHrhyZSA9Qun6dKVXBxtsp6uu1bkV12/kZzJx818nEvm5hTDAiVsqKEelmqGrlE7fNZIH3L7j02cr7/bo1fcUg/cf6B8qIA9g/7Xtb90JowCP7H6zAW0M+oayWar38bXcE9IjTyp71jyNdT2z9LrrS71NFsgdKXpOjP8fePHSyT+pBF41ctNfOzJhJE9Z9INvCJK1pt+2pwmCTdjUvt7iyDv2YcP7DwzGN91JAlxAmB8AMHQAQKsFB/pogE92KBtFLB1drIhjqWScjSRJDPvsStEYjkfZyJdhyuvyIJQx52z7+m3s+9iPn8f5S/A+5i/z63cGoT/TB7NHawjsdQAAAABJRU5ErkJggg==";
    static final String PHOENIX = "iVBORw0KGgoAAAANSUhEUgAAAEAAAAAQCAMAAACROYkbAAABp1BMVEUAAADvvCP6mBD0iCniYwf3bgzvoi7ziyn5TA3rKwDlegDbrwDe5QDOkhz15bDxjCjvqC7xrCvlAACeDgDlowDbtgDioizirDHxpyjvvy7ytirlcgDlu0f0wEb3yiboxESeABrbBwDlPwDlrADv1X7vozj/rTjrxQDOgRzgoiXMABLlWADbzADEgBvirzH2cyeeAADliwDT2wDSmhj0aSnuTA3lACzYyxLtkCW2NwXkrCnosELYWwflxADxfiyPMATyeAbkqybinyzWRQfLOAezBgDlYwDlrgD////VYhTvUgrfoRz2Vw3oSwfiQgeKBQDlhQDlPQDlmwD4aCWzIAD6zHA4CwD7qUSKHwTyQwn2czbZpg3PLwjqYwnfSgvuTAjHjwDlNQD0xln4kzrzPx+iMQT4uj76kxx0HwP3XRuobQbqpA/mZgviSQf46pH3tSb1iR2oPAbrtw7/wCz02FnxkiXXnRTl4qn7VQj7aQj5ggv6mgn2hCfxdCvtxAztuBjtvyXxoizsQAbvPgHvmC73wCj2uA30pA/zjinsxw3msRCvMQTQNxGYyynjAAAAjXRSTlMA//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////+Eytd9AAAB/UlEQVR42n2T/1PTQBDFN4mXnMhFQjWVGFNQVKAgYos0RZOCVSmgoqRQwaIChQJKgYLynWJLAfWP9jo60w65uD/dzL332XezewD/iuOFS0jgOVFCGCNJhIt1GaAOrtSDVxGZF67yMmlQJIQkpeHifaMP4Bpc9/SD6pdv8LJfbdIUSVK0JlaCm/8F6PItXdZVI6ApihYwXILmFrgNd7wBRG29629VScDQaBkBl6ClGe5B/X1PQJuqt7frapvx9wmuBB2NAEHo9E7QRdQHukq6qL+7mxJcgocAPfDIGxCiBOoPKVK4tzcsKS7BYwj2dDIAfVwEYdPkoyTU3x8iUd40MYpwfZW9eEL3ojrHjiA8ZXTmLOq3bTM2QAYHyUCscsbIon70LE43q6p8XvfiJQNQ6W8PJezh2Eg0OhIbthNDFUJEQKOvXo8ioap8M/b2HQMwjk0nmZiYTL2fmp6e+pCanEgkbQePW+mZ+MeZtFVV+j59HmMAZufmM05yYTG7tLyysryUXVxIOpn5uVnN+vI1jqzaafhYflg1cmbGTmWdtfWNjfU1J5uyM2Yuv7qZ30LpLW2zRvrtOwsg5o3c9s7u3v7B4VHh8GB/b3dnO2fkRe0Y/cDouCZBsVAoMgAlSjgpl0/Pwuc/C+fhs9Ny+cTQxJJYwr9MXKr91sXfDP8fPkFdP0lpLHQAAAAASUVORK5CYII=";
    static final String SCATHA = "iVBORw0KGgoAAAANSUhEUgAAAEAAAAAQCAMAAACROYkbAAAASFBMVEUAAAA3OVQfITMiJTwPEB0YGioxMkk7PVoTFCNPUXk/QWIlJzcsLTw3MEIwMUJBNEhTBggpKz4tMEUeCQktCAjm5ek9CAlIBwg6MF/aAAAAGHRSTlMA///////////////////////////////p3EQ2AAABJ0lEQVR42p1S7ZaEIAgVAyWZxj5n3v9NF1abs1n92LmHsAKuesG5CvCdVwOscP+FJ9916r4moIqvCQJqLWG4IwiH5QIQMardagDRRTW4JYgQQS0isuJMsMdvCfrYp6QO2ZRgvIsXtS4I9NR9r45EHg8RukiwuHMl/udungLoxmgNsKePEMjDPhcmHJSNLW5HgYOSKRhD0p0HUSNMVh9SBC/iy53beKNuEAlAwzMPQ34OBPatggX0HkNR/Rg/9Z9Gmeacl3Vdcp4nGfW0QetJ57JmT/OWN+fUzVOrDbHpLsv6er9f6yLWA9b7si17N0hV237tJC9bqpoSjKMSaA3ZP0bzyDWLtvKyEbcEbDNcGEq9TbSN0mEimcoJrtpbsPcfG3wS2/5X/ADjGQ4noVQfFQAAAABJRU5ErkJggg==";
    static final String BAL = "iVBORw0KGgoAAAANSUhEUgAAAEAAAAAQCAMAAACROYkbAAAANlBMVEUAAABIFQMrDAJQFwRcGQM/EgNnGwJzHgBuHgOFIwCVJwBfGQA1DwMwDQKxLgDvjQDONgD/rDQdwnMkAAAAEnRSTlMA//////////////////////9ewYY+AAABBUlEQVR42rWS4ZaEIAiFQSOb9Wrt+7/sgkp15pT/FkadyxfEkYiG8bAwjL6tY6IXTJHjsuj2WoCMe/4Dl7is6xLl7QHlacatg22bdkCfRPMOtm3ewc/nvzvodyDNJnfQ8MOUxG5ZWHJSy/L0BuU0Mq8CvIg5ewFuMuppYxcdvDT3Ai6pc4vLqs4CiC1uMlqfytV6xo33gHMCI6oLUgZy0j8mGYBiO6i5gAi2ZASca6SwOlB3YK9Ak/ouDbWNijm8AJqkkxNCEfWbmQzFfrYpt4ybmbw4hRGOOdWachwyhGt5Gt1Kndw/jJLT8bsfKZfwaMWn9s3PL0tyPY6aJbw9MOZ/qnH+AV7/D5q1MYlVAAAAAElFTkSuQmCC";
    static final String OBSIDIAN_GOLEM = "iVBORw0KGgoAAAANSUhEUgAAAEAAAAAQCAMAAACROYkbAAAAV1BMVEUAAAAfydjq9vMfpn9Z6sHP9f8FwboATX4MaI4Ni6I/qKw90+B77PZ6xrBY3+uR9v+q/+YFP2SA+9dM+Maa9/8n2KQP6qpDwp3S//Ka/+O58PIz/MTZ//QiOzLmAAAAHXRSTlMA/////////////////////////////////////+PFFs8AAAGVSURBVHjalZPhdqQgDIVjEIGMqzNAEGf6/s+5F2y3zrbTc5ofgnzJDQlA9G4DGx7tNDgfRIJ39L8xgdNru8yD4T/zxUMB8f47H/4hnpb1uszXdUHw7QYR+q2tceUrPstwgw3Ly0RDL/grTzleOeakoQkEfSWgT8PJSkqbplS2o4TtlcD2NJyVk7LZkv7QxI8ehm8bVLRGNlrycYz5qwf4EQ9+Wh4uy5qKlmLyXs1WME3rchl0siOuxvDpCf4kCN42NZWZixrZjK1QUMEueC5T0hz3ytP71gUBtSnIv1o6R+0slo0Pk7lzvZspeMNWWJVt5Z0V3pYJnBoncGLbJA5OZKz4KgyPue4zOEv1Yo1hJEBXCNcXiT95/8XiwdESlGaDrZ55fzD7/rPnIBUe45u00tsTQOD+6EOrBT0+OFZy5ewsmj89RiTI1mWu7SzsGPUeqHHqW+i8FQ/emwhO5FyOo7jKXkYVz9XJGLNrj9LW3ALAW88O3mbgxzF0HXjmqNiHa+frkFsj4tzpWYM3x87blYvnS/IXMfkZ+YUClDEAAAAASUVORK5CYII=";
    static final String ENDERMITE = "iVBORw0KGgoAAAANSUhEUgAAAEAAAAAQBAMAAABUyWQaAAAALVBMVEUAAABJKGJQMGk2G0s2HkhDJlqIKdFOLGg4I0g4Ikk8H1FAJlRYIy8zHURMJGqxHNbtAAAAD3RSTlMA///////////////////ljZ6mAAABO0lEQVR42m2RsU7CYBSFv1JzI8bBCww0DRGYTJgIL0AH4js4/VNnF+MKLjLasbCAMQy8AWFzJoYX0BDjYFggOkg6FAciFfROJycn370n1wbQtGOlK9Hhir9zAGBXOX4kLi7+CaQArOnaZlacbV3j7xLqp9Y0hoQw2FvxAVPKceJGibQAcvWl9UTx5YdgJKL3+5DGlTaytWw1ccxW2QCfGW/1vFifvG/taZJVVVXNeao5zd+UFPxdhBM6wbA/VHc80nbrTAUwiIBBgNRqRfMy/VWL49nRnTXXCwwDoggDkS+kaDe5LVfk/rXciwayFNm0FBkInQicQIPCZHIedLuulkstJDnCxwcNNCh4eu26TtDOlNQgCPiI2aScMAg78wfPHY1U8/mSASMGA7JpETphmBu+9dUbu6qq+9/8BgtkXFag9c9AAAAAAElFTkSuQmCC";
    static final String SILVERFISH = "iVBORw0KGgoAAAANSUhEUgAAAEAAAAAQBAMAAABUyWQaAAAAMFBMVEUAAABET1FTYGNca25xfoGdpqh+iox8hIUAAAAKCgoSEhIcHBwpKSk2NjZCQkKPmZu6KUsJAAAAEHRSTlMA////////////////////wFCLQwAAATZJREFUeNpVkLFKA0EQhv9sbohgscxWgUDYDYiEtOks06RR9jVs0vsCWrqkSBofwgfQMpDOMoeBCDZ2mbtCZJELFpe7nAPT7Hx8+/O3AcCMhlCjITKU41PQTQo6AFAAwMYxG8fHO6yHsr68qeqRJ+MaCJZisBQBIAEA2RdywdpVgA8d+NBBbVh6ukNjLCJZRKoB1jnvRT7qLwAVjhmSCpDXvjQkEc0MrHOWfdEEgCqDcS87ANgu32DGE+dPEvIAKWYRybWIMLNxbE8OZT3Uf2A451Aryi4S0xc55Fq0mP7n/a1DrVDwoYME8+tdPtAP+eDquywJ8M+g32MXbX4/z1o9m7V6T4ts+7i47KaYdlMqQGrlU1KyqZQzkc1MgiUESxFeRViK7dbZz1fW3DUVWFOB6QpYU/EH6ch8qFJ6AfsAAAAASUVORK5CYII=";
    static final String ENDER_DRAGON = "iVBORw0KGgoAAAANSUhEUgAAAEAAAAAQCAMAAACROYkbAAAAP1BMVEUAAAAAAAAQEwtcXWsdHRhIQExRUVstKC0+MkGaD5V1AHXCNrHsVM9SAFgqADT1b+nFs7bYzM66qav1ffXr6OlnvhacAAAAFXRSTlMA//////////////////////////9QsPovAAABQElEQVR42n1TAZLDIAhEFMWYtE17/3/rLWjv2iaWOGQyZtdlQaIRgQNjhWfQIaKvaQCTUghTAqFMWPKNoBQkdhHMn/uOdZZJMBfVwpwSs+WTAl5eXwhmCohs/4sHKdkPKc0UAC/iDAm/nRCUUpelFoSRlONZKjmLAl/klEG11dpUpwqEohtZNMtrLV6wyde11lWtjGFDnwuSHN8IzMks/3Oxthq8/qW2Vhf3IdS2ggFiQojWQZOvgGX1MtDLGPtcRGobGC4b4Ov1CrZluwC/NeBhBwdrvBa97bQT1n7Hh43F31yY/NLxj0dnKF5G7wpbvXIn+sHT0128IwQfsAVTVXTgB4OazU8F077nkWYKnh64f67AoyvopvZkJ6V3D5Ljx7UYIwAPvIT95sNggzOSnWQcZn1vCD755FbqnmXXQyW//v4NMafMz6sAAAAASUVORK5CYII=";
    /** From dragsim.co, which shows the items of the server's own resource pack. */
    static final String FROZEN_CORE = "iVBORw0KGgoAAAANSUhEUgAAABAAAAAQBAMAAADt3eJSAAAAHlBMVEUAAAAKDGmUtv8HAS4dKqFIYsL3//qIpusiLqEKFGlXszFaAAAACnRSTlMA////////////fokUVgAAAF9JREFUeNptzbENwkAQAMG5w5LTf7kBCxp46TMiSqBRSrHcgjtAIgZMQEDCRpMt/4qCRJ2+iHJsJNV+IkUZPJpUXZZ1kvTiRTrYIM2eFAP3t5G0y35u0noV403QsfzOHzKeDtHsO53WAAAAAElFTkSuQmCC";
    static final String ARCHFIEND_DICE = "iVBORw0KGgoAAAANSUhEUgAAAEAAAAAQCAYAAACm53kpAAAD/klEQVR42q2XTWxUVRTHf2ccjKUkIIWGhLiQVjetXtAqLQtduZgVLXkbQgFpU/wIFqlW4+IZE+JGlxrTKKFgTFw4iyZoAhsSookxMca6LI0YN8xQSyMdxo/qOy7ex9z3xUzt3OTl5t2Pc8/5n3P+91yhSTvI/QqCRiOCF/Rh02g+vk6By9SEDbRLDKovX1AKQAENzvyR2/SzM9ChEHz+Wg9YZIV3+O6e5xfXp45vlEBkqCI84b6GMYb5+flYf855nna0Jep4geEeEoFQ4x8KgMPVTCNPYbSZ7GKrRpMw2m7GGPr6+gASvbTB/OT5Ys2EgGQ3bUF6UwBsIXvdaYwxXHBGY4rNOseisIwrvXEAwtBXhBf4QQBmGFA/FQUQPmBQlQJesD4E5WdWm8ovrMcTDU9nGSj/ywOtA9GQ5sU8r1HOq6WJtgh+cT0qXHRGI8FiRUAeB3zinGgjAMIMT8Y8H45P8m2mtS+zT9sCQHY4azSWzwG0KQVCg8XysLas+YYBkAxRGnkAzjvHYyDpOkKwWVvkd6r8HYHgBZGnCDvoYJEVTtOv4Xl2dGyno7ltIxQ1SVyaYl9JRYJmzNPCWLJOGGEnVdYixRseh80UeYwdgeGN+9//7uM6K4Cwh66IE0LCBOE6yzxMt6W/xGqFBX7zSbDffYsj5c9zWXuvO83x8meR0hqjPWHAnWK8fDFa/5R7honybATafvc0J8vnoz1D7iQvls8BQpU1zvKLvMsN6aWT8Ouhk1X+BWCYr+UQ1+QWd1mizi3qVFlliT/pYTuHuSJHuCwValS5w1G+kqN8KT0BeGPMyRhzcpMaFe4wQVlO8oXcpu4DYOcwGVWePS8pPtDU/rz/ELz0eXmJJzkVZ36Ga+JmSsZccr+MsEmTYamJQ8N+n/s6xhhmnWOZIT3gnomxv+aUy3Y6DbGNR9hshWcjjxeoc4BdVLiLIrzE9wLwIftVERapMchuKtRQhCm+EYD3eFZB6GYrinCT1ag+kKD3EH5lxY8ASdXx2Vxqe04zfJDvWcn0W5wvbPDFAk9Tqampk9Op61kybeu8RLRYEdDwzOPumxhj+NQZtQ6TVO0fsv+AOxXV/orwtPsqxhg+dsYA4aFxh1KpxIwz7nvdfQVjDB85ExxgG71ssQgOxvlJAN7gUR1iF1XqAfv736nggTNJvw6xm8NcEYD3eUZBmOaaAMwyrAqMMScAZ3lOlQJvB+tPMKiFrOvNztkshPNzXjLnS6VSLkekz5DEO0CsaJOU373E26B5/RKXIMNsUtu79kbN4IF75XQed2SRWDg+TDcV1oKnbmONf88/ENwUf8WuyHC+iw4UoZcu67lMcGUKCyyjCMv8Ye1t7H+QTv4DJXO5F0wzb+UAAAAASUVORK5CYII=";
    static final String HIGH_CLASS_DICE = "iVBORw0KGgoAAAANSUhEUgAAAEAAAAAQCAYAAACm53kpAAAD/klEQVR42q2XTWxUVRTHf2ccjKUkIIWGhLiQVjetXtAqLQtduZgVLXkbQgFpU/wIFqlW4+IZE+JGlxrTKKFgTFw4iyZoAhsSookxMca6LI0YN8xQSyMdxo/qOy7ex9z3xUzt3OTl5t2Pc8/5n3P+91yhSTvI/QqCRiOCF/Rh02g+vk6By9SEDbRLDKovX1AKQAENzvyR2/SzM9ChEHz+Wg9YZIV3+O6e5xfXp45vlEBkqCI84b6GMYb5+flYf855nna0Jep4geEeEoFQ4x8KgMPVTCNPYbSZ7GKrRpMw2m7GGPr6+gASvbTB/OT5Ys2EgGQ3bUF6UwBsIXvdaYwxXHBGY4rNOseisIwrvXEAwtBXhBf4QQBmGFA/FQUQPmBQlQJesD4E5WdWm8ovrMcTDU9nGSj/ywOtA9GQ5sU8r1HOq6WJtgh+cT0qXHRGI8FiRUAeB3zinGgjAMIMT8Y8H45P8m2mtS+zT9sCQHY4azSWzwG0KQVCg8XysLas+YYBkAxRGnkAzjvHYyDpOkKwWVvkd6r8HYHgBZGnCDvoYJEVTtOv4Xl2dGyno7ltIxQ1SVyaYl9JRYJmzNPCWLJOGGEnVdYixRseh80UeYwdgeGN+9//7uM6K4Cwh66IE0LCBOE6yzxMt6W/xGqFBX7zSbDffYsj5c9zWXuvO83x8meR0hqjPWHAnWK8fDFa/5R7honybATafvc0J8vnoz1D7iQvls8BQpU1zvKLvMsN6aWT8Ouhk1X+BWCYr+UQ1+QWd1mizi3qVFlliT/pYTuHuSJHuCwValS5w1G+kqN8KT0BeGPMyRhzcpMaFe4wQVlO8oXcpu4DYOcwGVWePS8pPtDU/rz/ELz0eXmJJzkVZ36Ga+JmSsZccr+MsEmTYamJQ8N+n/s6xhhmnWOZIT3gnomxv+aUy3Y6DbGNR9hshWcjjxeoc4BdVLiLIrzE9wLwIftVERapMchuKtRQhCm+EYD3eFZB6GYrinCT1ag+kKD3EH5lxY8ASdXx2Vxqe04zfJDvWcn0W5wvbPDFAk9Tqampk9Op61kybeu8RLRYEdDwzOPumxhj+NQZtQ6TVO0fsv+AOxXV/orwtPsqxhg+dsYA4aFxh1KpxIwz7nvdfQVjDB85ExxgG71ssQgOxvlJAN7gUR1iF1XqAfv736nggTNJvw6xm8NcEYD3eUZBmOaaAMwyrAqMMScAZ3lOlQJvB+tPMKiFrOvNztkshPNzXjLnS6VSLkekz5DEO0CsaJOU373E26B5/RKXIMNsUtu79kbN4IF75XQed2SRWDg+TDcV1oKnbmONf88/ENwUf8WuyHC+iw4UoZcu67lMcGUKCyyjCMv8Ye1t7H+QTv4DJXO5F0wzb+UAAAAASUVORK5CYII=";
    static final String ARCHFIEND_DYE = "iVBORw0KGgoAAAANSUhEUgAAAEAAAAAQCAYAAACm53kpAAAC2UlEQVR42s2Xu08UURSHvzuzzMg8yBIDyywaEwoSsDLa0BjoSEwoND56SaSwsjH+E1YUaoyJiTQmFhIfdBILqUjQAhMSO2CC+CDszLAzu7PXYp0VyL6IO+ivmsx3z8w959x7zr1CSkkz5fP5pgOeZKcwDL0uC4KQydUHgr+UEEI6joPrugAkz1JKAbAwOiMNQ0fXVADCKG7735l2J2HbNpZlAeB5HoVCAQDD0FlbflHXZvj8FTrl/MubLj3nINt3llz/SfITVfZ25Bbrn1/VtV0YnZGtgqAcxXnTNDFNE8uysG2b41DN+VMwdW+Yi9Mltr5+592si+M4DVdfkpxWaisAifO2bTM4OFgLwnHIdauZn7o/jGVZ5HI5Lk6XYLvKkmVfT83YkQKQqKenh93dXY5b2b6zAJimie/7AOyud+bbbQXA8zx832djY4NCoYDv+3ied2xbINd/kvePu9ja2sLzPJ5dW2O7KHAchzCKG9o2Y0cqgknB2x+Qw+/S3AL5CXg36zJ/p5r57aJgem4A13UJsmFD2yAIOxOAJAj1nA6CsGG1b2cCrSSlFEIIOXF7fxsc6FgbFI7jSP6hNjc3Ras+nybPPM/fYH35Nd1oKKhUiNkjokjIyNhlFFS+LM2nxpMst1oFafGMQhfdaBgYtQkCxMSEUUwmZf7hwl25vfzmAA8I8Njj9PlLZDhBqjwMQhRUMnShoRERoaCioBIEIToiVd5rdDfkAGoT+05wRTd0KsSUKRERUaZEhZgKMYahkzbPaEpDrmvqAX56/GpT3so+ImJo/PohrlXYI/p9KPizR0uU0TUVlXS5pNSQAzU+NHaNj4sPG/JW9glfWXzEmbEpVpbmqjXg206BIiExMQrVWhFSokyZnzsBwH/BPy097dj3V5bmaly8Hbklk4vD4T56+GKRBp9cfSAWRmdkb9Y4MP7nTlDr4/v7vKl38aNQPNDnW50Dmtn/AhyJt6tiH5oAAAAAAElFTkSuQmCC";

    private Textures() {}

    static BufferedImage picture(String base64) {
        try {
            return ImageIO.read(new ByteArrayInputStream(Base64.getDecoder().decode(base64)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** A picture of the game, such as "item/diamond", as the resource packs that are on draw it. */
    static BufferedImage game(String name) {
        Identifier id = Identifier.withDefaultNamespace("textures/" + name + ".png");
        Minecraft mc = Minecraft.getInstance();
        if (mc != null) {
            try (InputStream in = mc.getResourceManager().open(id)) {
                BufferedImage picture = ImageIO.read(in);
                if (picture != null) return picture;
            } catch (IOException e) {
                Eclipse.LOG.warn("Could not read {} from the resource packs", id, e);
            }
        }
        try (InputStream in = Minecraft.class.getResourceAsStream("/assets/minecraft/" + id.getPath())) {
            return ImageIO.read(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** One of 16 by 16 pixels, whatever the pack's size. Of a moving picture it is the first one. 0 where nothing is. */
    private static int pixel(BufferedImage picture, int column, int row) {
        int size = picture.getWidth();
        int argb = picture.getRGB((column * 2 + 1) * size / 32, (row * 2 + 1) * size / 32);
        return argb >>> 24 < 128 ? 0 : argb | 0xFF000000;
    }

    /** A head with so many cubes along each pixel. Its face looks to you, and the middle is at 0. */
    static Voxels head(String skin, int per) {
        return head(picture(skin), per);
    }

    /** The same from the skin of a player or a mob, in any size. */
    static Voxels head(BufferedImage skin, int per) {
        int size = Math.max(1, skin.getWidth() / 64);
        IntBinaryOperator picture = (column, row) -> skin.getRGB(column * size, row * size);
        Voxels head = new Voxels();
        for (int layer = 0; layer < 2; layer++) {
            // What it wears stands out by one cube.
            int least = -4 * per - layer;
            int most = 4 * per - 1 + layer;
            int from = layer * 32;
            for (int a = least; a <= most; a++) for (int b = least; b <= most; b++) {
                int right = Math.clamp(Math.floorDiv(a, per) + 4, 0, 7);
                int up = Math.clamp(Math.floorDiv(b, per) + 4, 0, 7);
                put(head, a, least, b, picture.applyAsInt(from + 16 + right, up));
                put(head, a, most, b, picture.applyAsInt(from + 8 + right, up));
                put(head, a, b, least, picture.applyAsInt(from + 31 - right, 15 - up));
                put(head, least, b, a, picture.applyAsInt(from + right, 15 - up));
                put(head, most, b, a, picture.applyAsInt(from + 23 - right, 15 - up));
            }
            // The face last, so that its edge is whole.
            for (int a = least; a <= most; a++) for (int b = least; b <= most; b++) {
                put(head, a, b, most, picture.applyAsInt(from + 8 + Math.clamp(Math.floorDiv(a, per) + 4, 0, 7), 15 - Math.clamp(Math.floorDiv(b, per) + 4, 0, 7)));
            }
        }
        return head.done();
    }

    private static void put(Voxels model, int x, int y, int z, int argb) {
        if (argb >>> 24 > 127) model.put(x, y, z, argb | 0xFF000000);
    }

    /** An item as you hold it: its picture, a little thick. */
    static Voxels flat(BufferedImage picture, int per) {
        Voxels item = new Voxels();
        for (int x = 0; x < 16 * per; x++) for (int y = 0; y < 16 * per; y++) for (int z = 0; z < per; z++) {
            put(item, x - 8 * per, 8 * per - 1 - y, z - per / 2, pixel(picture, x / per, y / per));
        }
        return item.done();
    }

    /** A block with the same picture on all sides. */
    static Voxels block(BufferedImage picture) {
        Voxels block = new Voxels();
        for (int a = 0; a < 16; a++) for (int b = 0; b < 16; b++) {
            int argb = pixel(picture, a, 15 - b);
            for (int side = -8; side < 8; side += 15) block.put(a - 8, side, b - 8, argb).put(side, b - 8, a - 8, argb).put(a - 8, b - 8, side, argb);
        }
        return block.done();
    }

    /** Half as wide as the dragon egg is at each height, in pixels from below. */
    private static final int[] EGG = {5, 6, 6, 7, 7, 7, 7, 7, 6, 6, 6, 5, 5, 4, 3, 2};

    /** The dragon egg, empty inside, two cubes along each pixel. It goes from -15 to 16. */
    static Voxels egg() {
        BufferedImage picture = game("block/dragon_egg");
        Voxels egg = new Voxels();
        for (int y = 0; y < 32; y++) {
            int row = y / 2;
            int wide = EGG[row] * 2;
            int empty = row < 1 || row > 13 ? 0 : 2 * Math.min(EGG[row - 1], EGG[row + 1]) - 3;
            for (int x = -wide; x < wide; x++) for (int z = -wide; z < wide; z++) {
                float far = Math.max(Math.abs(x + 0.5f), Math.abs(z + 0.5f));
                if (far < empty) continue;
                // Each side shows the picture from the front.
                int column = Math.abs(z + 0.5f) == far ? x : z;
                egg.put(x, y - 15, z, pixel(picture, Math.floorDiv(column, 2) + 8, 15 - row));
            }
        }
        return egg.done();
    }
}
