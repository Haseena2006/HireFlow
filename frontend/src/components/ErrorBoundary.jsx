import { Component } from 'react'
import { ErrorState } from './ui/States'

export default class ErrorBoundary extends Component {
  state = { error: null }
  static getDerivedStateFromError(error) { return { error } }
  componentDidCatch(error, info) { console.error('UI error', error, info) }
  render() {
    if (this.state.error) {
      return <ErrorState message="This page hit an unexpected error." onRetry={() => this.setState({ error: null })} />
    }
    return this.props.children
  }
}
