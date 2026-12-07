package recycling;

final class BrowserStyles {
    static final String CSS = """
            :root {
              color-scheme: light;
              --ink: #1c302b;
              --muted: #54665e;
              --pine: #17483b;
              --lime: #def37d;
              --line: #d9e1d9;
              --paper: #f5f6f1;
              font: 100%/1.5 "Inter", system-ui, sans-serif;
              color: var(--ink);
              background: var(--paper);
            }
            *, *::before, *::after { box-sizing: border-box; }
            body, h1, h2, h3, p, dl, dd { margin: 0; }
            h1, h2, h3 { line-height: 1.15; text-wrap: balance; }
            h2 { font-size: 1.55rem; letter-spacing: -.035em; }
            h3 { font-size: 1.06rem; letter-spacing: -.017em; }
            body { font-variant-numeric: tabular-nums; }
            ::selection { color: var(--ink); background: var(--lime); }
            :focus-visible { outline: 3px solid #34775b; outline-offset: 4px; }
            .symbols, .sr-only { position: absolute; width: 1px; height: 1px; overflow: hidden; clip-path: inset(50%); }
            .icon { width: 1.1rem; height: 1.1rem; flex: none; fill: none; stroke: currentColor;
                    stroke-width: 1.7; stroke-linecap: round; stroke-linejoin: round; }
            .wrap { width: min(74rem, calc(100% - 4rem)); margin-inline: auto; }
            .skip { position: absolute; top: .6rem; left: 1rem; z-index: 2; transform: translateY(-160%);
                    padding: .5rem 1rem; color: white; background: var(--pine); }
            .skip:focus { transform: none; }
            .masthead { border-bottom: 1px solid var(--line); background: #fff; }
            .masthead-inner { min-height: 4.3rem; display: flex; align-items: center; justify-content: space-between; gap: 1rem; }
            .brand, .masthead time, .route-summary p, .route-summary p span, button {
              display: inline-flex; align-items: center;
            }
            .brand { gap: .55rem; color: var(--pine); font-size: 1.35rem; font-weight: 750; letter-spacing: -.04em; }
            .brand svg { width: 2rem; height: 2rem; }
            .masthead time { gap: .5rem; color: var(--muted); font-size: .9rem; }
            main { padding-block: 2rem 3rem; }
            .route-board {
              display: grid; grid-template-columns: 1fr 1fr; align-items: center;
              gap: 3rem; padding: 2rem 2.3rem; border-radius: 1rem;
              color: #fafcf5; background: var(--pine);
            }
            .route-summary h1 { font-size: 3rem; font-weight: 650; letter-spacing: -.04em; overflow-wrap: anywhere; }
            .route-summary p { flex-wrap: wrap; gap: .6rem .85rem; margin-top: .9rem; font-size: .95rem; color: #d9e9db; }
            .route-summary p span { gap: .5rem; }
            .route-summary p span + span { border-inline-start: 1px solid #78998b; padding-inline-start: .85rem; }
            .route-nav { min-width: 0; border-inline-start: 1px solid #54796b; padding-inline-start: 2.3rem; }
            .route-nav h2 { font-size: .875rem; font-weight: 550; color: #d9e9db; letter-spacing: 0; }
            .stops { display: flex; list-style: none; padding: .5rem; margin: .25rem -.5rem -.5rem; overflow-x: auto; }
            .stops li { flex: 1 0 7.3rem; min-width: 0; position: relative; }
            .stops li:not(:last-child)::before {
              content: ""; position: absolute; inset: .95rem 0 auto 1.9rem; border-top: 2px dashed #7b9c8b;
            }
            .stop { position: relative; display: block; padding: 0 .55rem .25rem 0; color: #f6faf3;
                    text-decoration: none; overflow-wrap: anywhere; }
            .stop:focus-visible { outline-color: var(--lime); outline-offset: 3px; }
            .marker { display: grid; place-items: center; width: 2rem; height: 2rem; margin-bottom: .5rem;
                      border: 1.5px solid #b2c9b9; border-radius: 50%; color: #e7efe8;
                      background: var(--pine); font-size: .8rem; font-weight: 700; transition: background-color .16s ease; }
            .stop[aria-current] .marker { border: 3px solid var(--pine); outline: 1.5px solid var(--lime);
                                         background: var(--lime); color: #213827; }
            .stop strong { display: block; line-height: 1.35; }
            .stop[aria-current] strong { color: var(--lime); }
            .stop:hover strong { text-decoration: underline; text-underline-offset: 3px; }
            .stop-details { display: block; color: #d3e2d7; margin-top: .15rem; font-size: .8rem; }
            .workspace { display: grid; grid-template-columns: minmax(0, 1.75fr) minmax(0, 1fr);
                         gap: 1.35rem; align-items: start; margin-top: 1.35rem; }
            .panel { min-width: 0; padding: 1.7rem 1.85rem; border: 1px solid var(--line); border-radius: .9rem; }
            .household { background: white; }
            .household-head { display: flex; justify-content: space-between; align-items: flex-start; gap: 1rem;
                              padding-bottom: 1.35rem; border-bottom: 1px solid var(--line); }
            .household-head h2 { overflow-wrap: anywhere; }
            .subtle, .empty-ranking, .empty-history { color: var(--muted); font-size: .9rem; }
            .subtle { margin-top: .28rem; }
            .points { display: flex; align-items: baseline; gap: .36rem; padding: .26rem .7rem;
                      background: #f0f5e0; color: #3e552c; border-radius: .5rem; font-size: .8rem; }
            .points strong { font-size: 1.12rem; }
            form { padding-block: 1.4rem; }
            .fields { display: grid; grid-template-columns: 1.15fr 1fr 1fr; gap: .85rem; margin: 1rem 0; }
            .fields > div { min-width: 0; }
            label { display: block; margin-bottom: .4rem; color: #394d44; font-size: .875rem; font-weight: 600; }
            input, select, button { font: inherit; border-radius: .5rem; }
            input, select { width: 100%; min-width: 0; min-height: 2.85rem; padding: .5rem .65rem;
                            font-size: 1rem; font-weight: 450; color: var(--ink); background: white;
                            border: 1px solid #83958b; caret-color: var(--pine); }
            input::placeholder { color: #69786f; }
            input:hover, select:hover { border-color: var(--pine); }
            button { min-height: 2.8rem; justify-content: center; gap: .4rem; padding: .5rem 1rem;
                     border: 1px solid var(--pine); background: var(--pine); color: white; font-weight: 650;
                     font-size: .95rem; cursor: pointer; transition: background-color .16s ease; }
            button:hover { background: #235e4b; }
            button:active { background: #10362b; }
            #pickup-status:not(:empty) { color: #265239; background: #edf5e8; padding: .7rem .9rem;
                                         margin-bottom: 1rem; border-radius: .5rem; font-weight: 600; }
            #pickup-status[role="alert"]:not(:empty) { color: #842c20; background: #fff0eb; }
            .history { border-top: 1px solid var(--line); padding-top: 1.3rem; }
            .empty-history { display: flex; align-items: center; gap: .6rem; margin-top: .85rem; }
            .empty-history .icon { color: #617768; }
            .history-table { overflow-x: auto; }
            table { width: 100%; margin-top: .75rem; border-collapse: collapse; font-size: .9rem; }
            th, td { padding: .56rem .35rem; text-align: left; }
            th:first-child { padding-inline-start: 0; }
            thead th { color: var(--muted); font-weight: 550; font-size: .8rem; border-bottom: 1px solid var(--line); }
            tbody th { font-weight: 600; }
            tbody tr + tr { border-top: 1px solid var(--line); }
            tr > :nth-child(n+3) { text-align: right; white-space: nowrap; }
            .report { background: #edf2e8; }
            .report h2 { font-size: 1.35rem; }
            .weights { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 1rem; margin-block: 1.4rem; }
            .weights div + div { border-inline-start: 1px solid #c9d5c6; padding-inline-start: 1.2rem; }
            .weights dt, .rate dt { color: #475c50; font-size: .875rem; }
            .weights dd { font-size: 1.9rem; font-weight: 650; line-height: 1.15; margin-top: .3rem; overflow-wrap: anywhere; }
            .weights dd span { font-size: 1rem; font-weight: 500; color: var(--muted); }
            .rate, .ranking li div { display: flex; justify-content: space-between; align-items: baseline; gap: 1rem; }
            .rate dd { font-size: .95rem; font-weight: 650; }
            .track { height: .45rem; margin: .45rem 0 1.45rem; border-radius: 1rem; background: #ccd9c6; overflow: hidden; }
            .track span { display: block; height: 100%; background: #34714f; }
            .report h3 { padding-top: 1.2rem; border-top: 1px solid #c9d5c6; font-size: .98rem; }
            .empty-ranking, .ranking { margin: .5rem 0 0; }
            .ranking { padding-inline-start: 1.5rem; font-size: .9rem; }
            .ranking li { padding: .32rem 0 .32rem .25rem; }
            .ranking li::marker { color: var(--muted); }
            @media (max-width: 55rem) {
              .wrap { width: calc(100% - 2.5rem); }
              .workspace { grid-template-columns: minmax(0, 1.55fr) minmax(0, 1fr); gap: 1rem; }
              .panel { padding: 1.25rem; }
              .route-board { gap: 1.5rem; padding: 1.6rem; }
              .route-summary h1 { font-size: 2.5rem; }
            }
            @media (max-width: 46rem) {
              main { padding-block: 1.2rem 2.5rem; }
              .workspace { grid-template-columns: 1fr; margin-top: 1rem; }
              .route-board { grid-template-columns: 1fr; gap: 1.25rem; }
              .route-nav { border: 0; border-top: 1px solid #54796b; padding: 1rem 0 0; }
              .route-summary h1 { font-size: 2.2rem; }
            }
            @media (max-width: 31rem) {
              .wrap { width: calc(100% - 1.75rem); }
              .masthead-inner { min-height: 3.6rem; }
              .masthead time { font-size: .8rem; }
              .masthead time .icon { display: none; }
              .brand { font-size: 1.15rem; }
              .brand svg { width: 1.7rem; height: 1.7rem; }
              .route-board, .panel { padding: 1.15rem; }
              .route-summary h1 { font-size: 2rem; }
              .fields { grid-template-columns: 1fr 1fr; gap: .75rem; }
              .fields > div:first-child { grid-column: 1 / -1; }
              button { width: 100%; }
            }
            @media (prefers-reduced-motion: reduce) {
              .marker, button { transition: none; }
            }
            """;
}
