import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import {
  DndContext, DragOverlay, KeyboardSensor, MouseSensor, TouchSensor, pointerWithin, rectIntersection, useDraggable, useDroppable, useSensor, useSensors,
} from '@dnd-kit/core'
import { Clock, GripVertical, MapPin } from 'lucide-react'
import Avatar from '../ui/Avatar'
import Modal from '../ui/Modal'
import { Textarea } from '../ui/Field'
import { applicationsApi } from '../../api/applications'
import { useToast } from '../../context/ToastContext'
import { errorMessage } from '../../lib/errors'
import { formatDays } from '../../lib/format'

/** The column under the pointer wins; keyboard drags (no pointer) fall back to rectangle overlap. */
const collision = (args) => {
  const hits = pointerWithin(args)
  return hits.length ? hits : rectIntersection(args)
}

function CardBody({ card, stages, onMoveRequest, dragging = false, handle }) {
  return (
    <div className={`surface rounded-xl p-3 shadow-card ${dragging ? 'rotate-1 border-royal-500 shadow-glow' : ''}`} data-testid="pipeline-card">
      <div className="flex items-start gap-2">
        <Avatar name={card.candidateName} size="sm" />
        <div className="min-w-0 flex-1">
          <Link to={`/app/candidates/${card.candidateId}`} className="block truncate text-sm font-semibold hover:text-royal-500" onPointerDown={(e) => e.stopPropagation()}>{card.candidateName}</Link>
          <p className="text-muted truncate text-xs">{card.jobTitle}</p>
        </div>
        {handle}
      </div>
      {card.location && <p className="text-muted mt-2 flex items-center gap-1 text-xs"><MapPin className="h-3 w-3" />{card.location}</p>}
      {card.skills?.length > 0 && <p className="text-muted mt-1 truncate text-[11px]">{card.skills.slice(0, 3).join(' · ')}</p>}
      <div className="mt-2 flex items-center justify-between gap-2">
        <span className="text-muted inline-flex items-center gap-1 text-[11px]" title="Time in this stage"><Clock className="h-3 w-3" />{formatDays(card.secondsInStage)}</span>
        {onMoveRequest && (
          <select
            className="input !w-auto !px-1.5 !py-0.5 !text-[11px]"
            aria-label={`Move ${card.candidateName} to stage`}
            value=""
            onPointerDown={(e) => e.stopPropagation()}
            onChange={(e) => e.target.value && onMoveRequest(card, e.target.value)}
          >
            <option value="">Move to…</option>
            {stages.filter((s) => s.code !== card.stageCode).map((s) => <option key={s.code} value={s.code}>{s.name}</option>)}
          </select>
        )}
      </div>
    </div>
  )
}

function DraggableCard({ card, stages, onMoveRequest }) {
  const { attributes, listeners, setNodeRef, isDragging } = useDraggable({ id: String(card.applicationId), data: { card } })
  return (
    <div ref={setNodeRef} className={isDragging ? 'opacity-30' : ''}>
      <CardBody
        card={card}
        stages={stages}
        onMoveRequest={onMoveRequest}
        handle={
          <button className="text-muted cursor-grab touch-none rounded p-0.5 hover:text-royal-500 active:cursor-grabbing" aria-label={`Drag ${card.candidateName}`} {...listeners} {...attributes}>
            <GripVertical className="h-4 w-4" />
          </button>
        }
      />
    </div>
  )
}

function Column({ column, stages, onMoveRequest }) {
  const { setNodeRef, isOver } = useDroppable({ id: column.stage.code })
  return (
    <section ref={setNodeRef} className={`flex w-64 shrink-0 flex-col rounded-2xl border p-2.5 transition ${isOver ? 'border-royal-500 bg-royal-500/10' : 'hairline surface-2'}`} aria-label={`${column.stage.name} column`} data-testid={`column-${column.stage.code}`}>
      <header className="mb-2.5 flex items-center gap-2 px-1.5 pt-1">
        <span className="h-2.5 w-2.5 rounded-full" style={{ background: column.stage.color }} />
        <h2 className="text-sm font-bold">{column.stage.name}</h2>
        <span className="ml-auto rounded-full bg-royal-500/15 px-2 py-0.5 text-xs font-bold" data-testid={`count-${column.stage.code}`}>{column.count}</span>
      </header>
      <div className="scroll-thin min-h-[6rem] flex-1 space-y-2.5 overflow-y-auto" style={{ maxHeight: 'calc(100vh - 17rem)' }}>
        {column.cards.map((c) => <DraggableCard key={c.applicationId} card={{ ...c, stageCode: column.stage.code }} stages={stages} onMoveRequest={onMoveRequest} />)}
        {column.cards.length === 0 && <p className="text-muted rounded-xl border border-dashed hairline px-3 py-6 text-center text-xs">Drop a candidate here</p>}
      </div>
    </section>
  )
}

/**
 * Kanban board. Moves are optimistic: the card moves instantly, the change is saved through
 * PUT /applications/{id}/stage and rolled back with an error toast if the API rejects it.
 */
export default function PipelineBoard({ columns: initial, onSaved }) {
  const toast = useToast()
  const [columns, setColumns] = useState(initial)
  const [active, setActive] = useState(null)
  const [pending, setPending] = useState(null) // { card, toStage } awaiting a comment (rejections)
  const [comment, setComment] = useState('')

  useEffect(() => setColumns(initial), [initial])

  const sensors = useSensors(
    useSensor(MouseSensor, { activationConstraint: { distance: 6 } }),
    useSensor(TouchSensor, { activationConstraint: { delay: 180, tolerance: 8 } }),
    useSensor(KeyboardSensor),
  )
  const stages = columns.map((c) => c.stage)

  const applyMove = (state, card, toCode) => {
    const next = state.map((col) => ({ ...col, cards: col.cards.filter((x) => x.applicationId !== card.applicationId) }))
    return next.map((col) => {
      if (col.stage.code !== toCode) return { ...col, count: col.cards.length }
      const moved = { ...card, stageEnteredAt: new Date().toISOString(), secondsInStage: 0 }
      delete moved.stageCode
      const cards = [moved, ...col.cards]
      return { ...col, cards, count: cards.length }
    })
  }

  const commit = async (card, toCode, note) => {
    const snapshot = columns
    setColumns((s) => applyMove(s, card, toCode))
    try {
      await applicationsApi.moveStage(card.applicationId, toCode, note || undefined)
      toast.success(`${card.candidateName} moved to ${stages.find((s) => s.code === toCode)?.name}`)
      onSaved?.()
    } catch (err) {
      setColumns(snapshot)
      toast.error(errorMessage(err, 'Could not move the candidate.'))
    }
  }

  const requestMove = (card, toCode) => {
    if (!toCode || toCode === card.stageCode) return
    if (toCode === 'REJECTED') { setComment(''); setPending({ card, toCode }); return }
    commit(card, toCode)
  }

  const onDragEnd = ({ active: a, over }) => {
    setActive(null)
    if (!over) return
    const card = a.data.current.card
    requestMove(card, over.id)
  }

  return (
    <>
      <DndContext sensors={sensors} collisionDetection={collision} autoScroll={false} onDragStart={({ active: a }) => setActive(a.data.current.card)} onDragEnd={onDragEnd} onDragCancel={() => setActive(null)}>
        <div className="scroll-thin -mx-4 flex gap-3 overflow-x-auto px-4 pb-4 sm:-mx-6 sm:px-6">
          {columns.map((col) => <Column key={col.stage.code} column={col} stages={stages} onMoveRequest={requestMove} />)}
        </div>
        <DragOverlay>{active ? <div className="w-64"><CardBody card={active} stages={stages} dragging /></div> : null}</DragOverlay>
      </DndContext>

      <Modal
        open={Boolean(pending)}
        onClose={() => setPending(null)}
        size="sm"
        title="Reject candidate"
        description={pending?.card.candidateName}
        footer={
          <>
            <button className="btn-secondary" onClick={() => setPending(null)}>Cancel</button>
            <button className="btn-danger" onClick={() => { const p = pending; setPending(null); commit(p.card, p.toCode, comment.trim()) }}>Reject</button>
          </>
        }
      >
        <label className="label" htmlFor="reject-note">Reason (optional)</label>
        <Textarea id="reject-note" rows={3} value={comment} onChange={(e) => setComment(e.target.value)} />
      </Modal>
    </>
  )
}
