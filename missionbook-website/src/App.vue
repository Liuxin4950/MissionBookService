<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue'

const menuOpen = ref(false)

const steps = [
  { number: '01', title: '目标与节点', description: '把长期的方向写下来，拆成能够继续前进的节点。' },
  { number: '02', title: '任务与排期', description: '把下一步放进日程，在今天真正开始。' },
  { number: '03', title: '执行事实', description: '开始、暂停、继续与结束，都留下一条真实时间线。' },
  { number: '04', title: '经历与材料', description: '文字、代码、图片、文件与补记，保留过程的来处。' },
  { number: '05', title: '回看与总结', description: '从任务到目标整理经历，让下一次出发有迹可循。' },
] as const

const features = [
  {
    number: '一',
    title: '数据只在本机',
    description: 'Windows、Android 与浏览器分别保存本地数据，没有云端自动同步。备份以 ZIP 完整导入恢复，密钥不进入备份。',
    mark: '本地优先',
  },
  {
    number: '二',
    title: '助手理解上下文',
    description: '模型、思考档位与权限可以独立配置。助手可以读取真实日程、规划任务、补记历史，也能写入记忆。',
    mark: '由你配置',
  },
  {
    number: '三',
    title: '行动留下痕迹',
    description: '从排期到执行、从材料到总结，保存真实变化。修正以追加方式留下，不让后来改写曾经发生的事。',
    mark: '持续回看',
  },
] as const

const closeMenu = () => {
  menuOpen.value = false
}

const handleKeydown = (event: KeyboardEvent) => {
  if (event.key === 'Escape') closeMenu()
}

let revealObserver: IntersectionObserver | undefined

onMounted(() => {
  window.addEventListener('keydown', handleKeydown)

  if (!('IntersectionObserver' in window)) return

  revealObserver = new IntersectionObserver(
    (entries, observer) => {
      for (const entry of entries) {
        if (!entry.isIntersecting) continue
        entry.target.classList.add('is-visible')
        observer.unobserve(entry.target)
      }
    },
    { threshold: 0.12, rootMargin: '0px 0px -36px 0px' },
  )

  document.documentElement.classList.add('motion-ready')
  document.querySelectorAll('.reveal').forEach((element) => {
    revealObserver?.observe(element)
  })
})

onUnmounted(() => {
  window.removeEventListener('keydown', handleKeydown)
  revealObserver?.disconnect()
  document.documentElement.classList.remove('motion-ready')
})
</script>

<template>
  <div class="site-shell">
    <header class="site-header">
      <a class="brand" href="#top" aria-label="MissionBook 首页" @click="closeMenu">
        <img src="/images/mark.svg" alt="" width="38" height="30" />
        <span class="brand-copy">
          <span class="brand-name">Mission Book</span>
          <span class="brand-caption">A BOOK OF ACTIONS</span>
        </span>
      </a>

      <button
        class="menu-toggle"
        type="button"
        :aria-expanded="menuOpen"
        aria-controls="site-navigation"
        :aria-label="menuOpen ? '关闭导航菜单' : '打开导航菜单'"
        @click="menuOpen = !menuOpen"
      >
        <span></span>
        <span></span>
      </button>

      <nav
        id="site-navigation"
        class="site-nav"
        :class="{ 'is-open': menuOpen }"
        aria-label="主导航"
      >
        <a href="#way" @click="closeMenu">方法</a>
        <a href="#features" @click="closeMenu">能力</a>
        <a class="nav-cta" href="#get" @click="closeMenu">获取</a>
      </nav>
    </header>

    <main id="main">
      <section id="top" class="hero page-width" aria-labelledby="hero-title">
        <p class="vertical-note" aria-hidden="true">把想做的事，写成一页一页的真实</p>

        <div class="hero-copy reveal">
          <p class="eyebrow"><span class="eyebrow-dot"></span> 一本记录行动的书</p>
          <h1 id="hero-title">让想做的事，<br />有一条<span class="ink-underline">清晰的路</span>。</h1>
          <p class="hero-lead">
            目标写下方向，大纲铺出路径，任务落到今天。执行过什么就记下什么，材料与修正都留在原处。可配置的 AI
            助手陪你回看，也陪你重新安排。
          </p>
          <div class="hero-actions">
            <a class="button button-primary" href="#get">
              翻开第一页
              <svg viewBox="0 0 20 20" aria-hidden="true">
                <path d="M3.5 10h12m-5-5 5 5-5 5" />
              </svg>
            </a>
            <a class="text-link" href="#way">先了解方法 <span aria-hidden="true">↓</span></a>
          </div>
          <div class="hero-footnote">
            <span>LOCAL FIRST</span><span class="footnote-rule"></span><span>从今天开始，慢慢写</span>
          </div>
        </div>

        <div class="hero-art reveal">
          <div class="art-orbit orbit-one" aria-hidden="true"></div>
          <div class="art-orbit orbit-two" aria-hidden="true"></div>
          <figure class="hero-figure">
            <img
              src="/images/hero-path.webp"
              alt="摊开的行动笔记与从目标延伸出去的路径"
              width="1536"
              height="1024"
              fetchpriority="high"
              decoding="async"
            />
          </figure>
          <div class="hero-stamp" aria-hidden="true">
            <span>第 壹 册</span><i></i><span>记录当下</span>
          </div>
          <span class="art-index" aria-hidden="true">MB · 001</span>
        </div>

        <a class="scroll-cue" href="#way" aria-label="向下阅读：从方向到事实">
          <span class="scroll-line"></span><span>SCROLL TO EXPLORE</span>
        </a>
      </section>

      <section id="way" class="content-section page-width" aria-labelledby="way-title">
        <div class="section-heading reveal">
          <p class="chapter-label">CHAPTER <span>一</span></p>
          <h2 id="way-title">从方向到事实</h2>
          <span class="heading-rule" aria-hidden="true"></span>
          <p class="section-aside">每一步，都有它的位置。</p>
        </div>

        <div class="journey-grid">
          <figure class="journey-art reveal">
            <img
              src="/images/journey-garden.webp"
              alt="像庭园一样展开的目标路径与行动记录"
              width="1518"
              height="887"
              loading="lazy"
              decoding="async"
            />
            <figcaption><span>一段正在生长的旅程</span><span>FIG. 01</span></figcaption>
          </figure>

          <ol class="journey-list">
            <li v-for="step in steps" :key="step.number" class="journey-step reveal">
              <span class="step-number">{{ step.number }}</span>
              <div>
                <h3>{{ step.title }}</h3>
                <p>{{ step.description }}</p>
              </div>
              <span class="step-arrow" aria-hidden="true">↗</span>
            </li>
          </ol>
        </div>
      </section>

      <section id="features" class="content-section feature-section" aria-labelledby="features-title">
        <div class="page-width">
          <div class="section-heading reveal">
            <p class="chapter-label">CHAPTER <span>二</span></p>
            <h2 id="features-title">安静，但可靠</h2>
            <span class="heading-rule" aria-hidden="true"></span>
            <p class="section-aside">把注意力，留给正在做的事。</p>
          </div>

          <div class="feature-grid">
            <article v-for="feature in features" :key="feature.number" class="feature-card reveal">
              <div class="card-topline">
                <span class="card-number">{{ feature.number }}</span>
                <span class="card-mark">{{ feature.mark }}</span>
              </div>
              <h3>{{ feature.title }}</h3>
              <p>{{ feature.description }}</p>
              <span class="card-bottom-rule" aria-hidden="true"></span>
            </article>
          </div>
        </div>
      </section>

      <section class="quote-section page-width reveal" aria-label="设计手记">
        <span class="quote-mark" aria-hidden="true">“</span>
        <blockquote>成长要发生在<br class="quote-break" />理解、行动、经历和判断里。</blockquote>
        <p>MISSION BOOK <span>·</span> 设计手记</p>
        <span class="quote-flower" aria-hidden="true">✳</span>
      </section>

      <section id="get" class="get-section page-width" aria-labelledby="get-title">
        <div class="get-copy reveal">
          <p class="chapter-label">CHAPTER <span>三</span></p>
          <h2 id="get-title">取一本回家</h2>
          <p class="get-lead">
            MissionBook 当前为本地试用版，采用 MIT 许可。可从项目源码自行构建；尚未公开发布可直接下载的安装包。
          </p>
          <a
            class="button button-primary source-button"
            href="https://github.com/Liuxin4950/MissionBook"
            target="_blank"
            rel="noreferrer"
          >
            查看项目源码
            <svg viewBox="0 0 20 20" aria-hidden="true">
              <path d="M4 10h11m-4-5 5 5-5 5M13 4v2" />
            </svg>
          </a>
          <p class="release-note"><span></span>浏览器预览与原生应用分别保存数据，不会自动同步。</p>
        </div>
        <figure class="get-art reveal">
          <div class="book-frame">
            <img
              src="/images/memory-notebook.webp"
              alt="一本打开的笔记本，记录着行动与记忆"
              width="1536"
              height="1024"
              loading="lazy"
              decoding="async"
            />
          </div>
          <figcaption>为下一段旅程，留一页空白。</figcaption>
        </figure>
      </section>
    </main>

    <footer class="site-footer page-width">
      <a class="footer-brand" href="#top" @click="closeMenu">
        <img src="/images/mark.svg" alt="" width="28" height="22" />
        <span>MISSION BOOK</span>
      </a>
      <p>让方向成为今天的行动</p>
      <p>© 2026 LIUXIN <span class="footer-divider">·</span> MIT LICENSE</p>
    </footer>
  </div>
</template>
