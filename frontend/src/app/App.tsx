import { Link, Route, Routes } from 'react-router'

import { CatalogPage } from '../features/catalog/CatalogPage'
import { DatasetPage } from '../features/dataset-detail/DatasetPage'
import styles from './App.module.css'

export function App() {
  return (
    <>
      <header className={styles.bar}>
        <Link to="/">Data Classification Workbench</Link>
      </header>
      <main className={styles.main}>
        <Routes>
          <Route path="/" element={<CatalogPage />} />
          <Route path="/datasets/:id" element={<DatasetPage />} />
          <Route path="*" element={<NotFoundPage />} />
        </Routes>
      </main>
    </>
  )
}

function NotFoundPage() {
  return (
    <>
      <h1>Page not found</h1>
      <p>
        There is nothing at this address. <Link to="/">See all datasets</Link>
      </p>
    </>
  )
}
