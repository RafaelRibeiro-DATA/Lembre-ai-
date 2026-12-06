    # Lembra Aí — app Android de lembretes

App de lembretes com notificações de verdade. Os avisos chegam com o app fechado e voltam a funcionar sozinhos depois que o celular reinicia.

## O que o app faz
- Lembretes **em intervalos** (ex.: beber água a cada 2 h, das 07:00 às 22:00) ou em **horário fixo** (ex.: creatina às 08:00)
- Escolha dos dias da semana, da quantidade e da categoria
- Na notificação: **Feito** (registra) e **Adiar 10 min**
- **Insistir**: se você não marcar, o aviso se repete a cada 10 min, até 3 vezes
- Progresso do dia, histórico dos últimos 7 dias e tela de ajustes (permissões e bateria)

## Como gerar o arquivo .apk

### Opção 1 — pelo GitHub (não precisa instalar nada no computador)
1. Crie uma conta grátis em github.com e clique em **New repository** (pode ser privado).
2. Na página do repositório, clique em **uploading an existing file** e arraste **todo o conteúdo desta pasta**, incluindo a pasta `.github`. Depois clique em **Commit changes**.
3. Abra a aba **Actions**. A tarefa "Gerar APK" começa sozinha e leva uns 3 a 5 minutos.
4. Quando ficar verde, clique nela e baixe **LembraAi-apk** (vem em .zip, com o `LembraAi.apk` dentro).

> Se a pasta `.github` não aparecer ao arrastar (ela fica oculta em alguns computadores), crie no GitHub o arquivo `.github/workflows/build.yml` com **Add file → Create new file** e cole o conteúdo do arquivo de mesmo nome.

### Opção 2 — pelo Android Studio (computador)
1. Instale o Android Studio (grátis) e abra esta pasta com **Open**.
2. Espere ele terminar de preparar o projeto e clique em **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.
3. O arquivo aparece em `app/build/outputs/apk/`.

## Como instalar no celular
1. Mande o `LembraAi.apk` pro celular (WhatsApp, Drive, cabo...).
2. Toque no arquivo. Se o Android pedir, permita **instalar apps desconhecidos** para esse app (WhatsApp, Arquivos etc.).
3. Se o Play Protect avisar que o app é desconhecido, toque em **Mais detalhes → Instalar mesmo assim**. Isso acontece com qualquer app que não veio da Play Store.
4. Abra o app e **permita as notificações**.
5. Em **Ajustes** dentro do app, toque em **Liberar bateria**. Em Samsung, Xiaomi e Motorola isso evita que os avisos atrasem.

## Trocar o ícone pela sua imagem
- **No Android Studio:** clique com o botão direito em `app/src/main/res` → **New → Image Asset**, escolha sua imagem e confirme. Depois gere o APK de novo.
- **No celular, sem mexer no projeto:** muitos launchers (por exemplo, Nova Launcher, e alguns da Samsung e da Xiaomi) deixam trocar o ícone de qualquer app: toque e segure o ícone → Editar.
