import { Component, OnInit, input, output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { EditableNodeType, NodeFields, RoadmapNode, RoadmapNodeType } from './roadmaps-api.service';

export interface NodeFormValue extends NodeFields
{
    type: EditableNodeType;
}

@Component({
    selector: 'app-node-form',
    imports: [FormsModule],
    templateUrl: './node-form.component.html',
    styleUrl: './node-form.component.css'
})
export class NodeFormComponent implements OnInit
{
    readonly node = input<RoadmapNode | null>(null);
    readonly labels = input.required<Record<RoadmapNodeType, string>>();
    readonly saving = input(false);
    readonly error = input('');
    readonly save = output<NodeFormValue>();
    readonly cancel = output<void>();

    protected readonly types: EditableNodeType[] = ['MODULE', 'LESSON', 'EXERCISE', 'RESOURCE', 'NOTE'];
    protected type: EditableNodeType = 'MODULE';
    protected title = '';
    protected content = '';
    protected url = '';
    protected duration: number | null = null;

    ngOnInit(): void
    {
        const node = this.node();
        if(!node || node.type === 'ROADMAP')
            return;

        this.type = node.type;
        this.title = node.title;
        this.content = node.content ?? '';
        this.url = node.url ?? '';
        this.duration = node.estimatedDurationMinutes ?? null;
    }

    protected hasDuration(): boolean
    {
        return this.type === 'LESSON' || this.type === 'EXERCISE';
    }

    protected hasContent(): boolean
    {
        return this.hasDuration() || this.type === 'NOTE';
    }

    protected canSave(): boolean
    {
        if(this.saving() || !this.title.trim() || this.title.trim().length > 255)
            return false;

        if(this.type === 'RESOURCE')
            return !!this.url.trim() && this.url.trim().length <= 2048;

        if(this.hasContent() && !this.content.trim())
            return false;

        if(this.hasDuration())
        {
            const duration = this.duration;
            return duration !== null && Number.isInteger(duration) && duration > 0 && duration <= 2147483647;
        }

        return true;
    }

    protected submit(): void
    {
        if(!this.canSave())
            return;

        const value: NodeFormValue = { type: this.type, title: this.title.trim() };
        if(this.hasContent())
            value.content = this.content;
        if(this.type === 'RESOURCE')
            value.url = this.url.trim();
        if(this.hasDuration() && this.duration !== null)
            value.estimatedDurationMinutes = this.duration;

        this.save.emit(value);
    }
}
