import { expect, test } from '@playwright/test'

test('upload, review, tag, find and delete a dataset', async ({ page }) => {
  // Unique names, so the test also works in a catalog that already has data.
  const name = `Browser test ${Date.now()}`
  const tag = `tag ${Date.now()}`
  const orderState = page.getByRole('row', { name: /^order_state/ })
  const datasetCount = page.getByRole('main').getByRole('status')

  await test.step('upload a file', async () => {
    await page.goto('/')
    await page.getByRole('button', { name: 'Upload CSV' }).click()
    await page.getByLabel(/choose a csv file/i).setInputFiles('../samples/transactions.csv')
    await page.getByLabel('Name').fill(name)
    await page.getByRole('button', { name: 'Upload', exact: true }).click()

    await expect(page.getByRole('heading', { name })).toBeVisible()
  })

  await test.step('see what was found, and why', async () => {
    const reference = page.getByRole('row', { name: /^reference/ })
    await expect(reference).toContainText('Financial')
    await expect(reference).toContainText('look like payment card numbers')
    await expect(page.getByText('0 of 9 reviewed')).toBeVisible()
  })

  await test.step('correct a wrong recommendation', async () => {
    await expect(orderState).toContainText('Geographic')
    await orderState.getByLabel('Change classification').selectOption('General')

    await expect(orderState.getByRole('status')).toHaveText('Changed')
  })

  await test.step('add a new tag', async () => {
    await orderState.getByRole('button', { name: 'Add tags on order_state' }).click()
    const dialog = page.getByRole('dialog')
    await dialog.getByRole('textbox', { name: 'New tag' }).fill(tag)
    await dialog.getByRole('button', { name: 'Create tag' }).click()
    await expect(dialog.getByRole('checkbox', { name: tag })).toBeChecked()
    await dialog.getByRole('button', { name: 'Apply tags' }).click()

    await expect(dialog).toBeHidden()
  })

  await test.step('find everything saved after a reload', async () => {
    await page.reload()

    await expect(page.getByText('1 of 9 reviewed')).toBeVisible()
    await expect(orderState.getByRole('status')).toHaveText('Changed')
    await expect(orderState.getByLabel('Change classification')).toHaveValue('GENERAL')
    await expect(orderState).toContainText(tag)
  })

  await test.step('find the dataset by tag and column name', async () => {
    await page.getByRole('link', { name: 'All datasets' }).click()
    await page.getByRole('combobox', { name: 'Tag' }).selectOption(tag)
    await page.getByRole('searchbox').fill('order_state')

    await expect(page).toHaveURL(/q=order_state/)
    await expect(datasetCount).toHaveText('1 dataset')
    await page.getByRole('link', { name }).click()
  })

  await test.step('delete the dataset and the tag', async () => {
    await page.getByRole('button', { name: 'Delete dataset' }).click()
    await page.getByRole('dialog').getByRole('button', { name: 'Delete dataset' }).click()
    await expect(page.getByRole('heading', { name: 'Datasets' })).toBeVisible()
    await expect(page.getByRole('link', { name })).toHaveCount(0)

    await page.getByRole('link', { name: 'Tags' }).click()
    await page.getByRole('button', { name: `Delete ${tag}` }).click()
    await page.getByRole('dialog').getByRole('button', { name: 'Delete tag' }).click()
    await expect(page.getByText(`Deleted “${tag}”.`)).toBeVisible()
  })
})
