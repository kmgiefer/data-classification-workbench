import { useEffect, useRef } from 'react'
import { Link, NavLink, Route, Routes, useLocation } from 'react-router'

import { ErrorBoundary } from '../components/ErrorBoundary'
import { CatalogPage } from '../features/catalog/CatalogPage'
import { DatasetPage } from '../features/dataset-detail/DatasetPage'
import { TagsPage } from '../features/tags/TagsPage'
import styles from './App.module.css'

export function App() {
  const { pathname } = useLocation()
  const main = useRef<HTMLElement>(null)
  const shownPath = useRef(pathname)

  // A browser does this itself when it loads a page, but not when only the address changes.
  useEffect(() => {
    if (shownPath.current !== pathname) {
      shownPath.current = pathname
      main.current?.focus({ preventScroll: true })
      window.scrollTo(0, 0)
    }
  }, [pathname])

  return (
    <>
      <a className={styles.skip} href="#main">
        Skip to content
      </a>
      <header className={styles.bar}>
        <Link to="/">Data Classification Workbench</Link>
        <nav aria-label="Main">
          <NavLink to="/" end>
            Datasets
          </NavLink>
          <NavLink to="/tags">Tags</NavLink>
        </nav>
      </header>
      <main ref={main} id="main" tabIndex={-1} className={styles.main}>
        <ErrorBoundary key={pathname}>
          <Routes>
            <Route path="/" element={<CatalogPage />} />
            <Route path="/datasets/:id" element={<DatasetPage />} />
            <Route path="/tags" element={<TagsPage />} />
            <Route path="*" element={<NotFoundPage />} />
          </Routes>
        </ErrorBoundary>
      </main>
    </>
  )
}

function NotFoundPage() {
  return (
    <>
      <title>Page not found | Data Classification Workbench</title>
      <h1>Page not found</h1>
      <p>
        There is nothing at this address. <Link to="/">See all datasets</Link>
      </p>
    </>
  )
}
