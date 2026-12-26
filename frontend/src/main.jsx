import React from 'react'
import {
    createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'
import Session from './App'
createRoot(document.getElementById('root')).render(
  <BrowserRouter>
    <Session />
  </BrowserRouter>,
)
