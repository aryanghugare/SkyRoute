import '@fontsource-variable/overpass/index.css'
import '@fontsource/b612/400.css'
import '@fontsource/b612/700.css'
import './index.css'

import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { Provider } from 'react-redux'
import { RouterProvider } from 'react-router/dom'
import { createBrowserRouter } from 'react-router'

import { createStore } from '@/app/store'
import { routes } from '@/routes'

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <Provider store={createStore()}>
      <RouterProvider router={createBrowserRouter(routes)} />
    </Provider>
  </StrictMode>,
)
